/**
 * script.js — Painel de Tarefas
 * Integrado com API Spring Boot em http://localhost:8080/lista-tarefas/
 *
 * Organização:
 *   1. CONFIG      — base URL e mapeamento de campos da API
 *   2. TaskAPI     — camada de comunicação HTTP com o backend
 *   3. TaskStore   — estado local (cache da última resposta da API)
 *   4. TaskUI      — renderização e manipulação do DOM
 *   5. TaskApp     — orquestrador: eventos e fluxo principal
 *
 * Contrato com o backend (TarefaController):
 *   POST   /lista-tarefas/tarefa/registro        → cria tarefa
 *   GET    /lista-tarefas/tarefa?page=0&size=100 → lista paginada
 *   GET    /lista-tarefas/tarefa/{tarefaId}       → busca por UUID
 *   PUT    /lista-tarefas/tarefa/{tarefaId}        → atualiza tarefa
 *   DELETE /lista-tarefas/tarefa/{tarefaId}        → remove tarefa (200 + texto)
 */

'use strict';

/* ============================================================
   CONSTANTES
   ============================================================ */

const FILTER = Object.freeze({ ALL: 'all', PENDING: 'pending', DONE: 'done' });

const PRIORITY = Object.freeze({ HIGH: 'high', MEDIUM: 'medium', LOW: 'low', NONE: null });

const STATUS_API = Object.freeze({ PENDENTE: 'PENDENTE', CONCLUIDA: 'CONCLUIDA' });

const EMPTY_MESSAGES = Object.freeze({
  [FILTER.ALL]:     'Nenhuma tarefa cadastrada ainda.',
  [FILTER.PENDING]: 'Nenhuma tarefa pendente. Tudo em dia! ✓',
  [FILTER.DONE]:    'Nenhuma tarefa concluída ainda.',
});

/* ============================================================
   1. CONFIG — Configuração central da API
   Altere apenas aqui se a URL ou os campos mudarem.
   ============================================================ */

const CONFIG = Object.freeze({
  BASE_URL:  'http://localhost:8080/lista-tarefas/tarefa',
  PAGE_SIZE: 100,

  /**
   * Mapeia o objeto retornado pela API para o modelo interno do frontend.
   *
   * Campo API       → Campo interno
   * tarefaId        → id
   * titulo          → title
   * status (string) → done (boolean)
   * prioridade      → priority (extensão futura)
   *
   * @param {Object} apiObj
   * @returns {Task}
   */
  fromApi(apiObj) {
    return {
      id:       apiObj.tarefaId,
      title:    apiObj.titulo,
      done:     apiObj.status === STATUS_API.CONCLUIDA,
      priority: apiObj.prioridade ?? PRIORITY.NONE,
    };
  },

  /**
   * Mapeia o modelo interno para o TarefaRecordDTO esperado pelo backend.
   *
   * IMPORTANTE — regra do updateTarefa no service:
   *   tarefaModel.setTitulo(tarefaRecordDTO.titulo())
   *   tarefaModel.setStatus(tarefaRecordDTO.status())
   * O backend sempre grava titulo E status juntos no PUT.
   * Por isso o toApi SEMPRE inclui ambos os campos, mesmo no toggle de status,
   * buscando o titulo atual da tarefa no cache local (task.title).
   *
   * @param {{ title: string, done: boolean, priority?: string }} task
   * @returns {Object}
   */
  toApi(task) {
    const body = {
      titulo: task.title,                                          // obrigatório no PUT
      status: task.done ? STATUS_API.CONCLUIDA : STATUS_API.PENDENTE, // obrigatório no PUT
    };
    if (task.priority != null) {
      body.prioridade = task.priority;
    }
    return body;
  },
});

/* ============================================================
   2. TASKAPI — Camada HTTP
   Responsabilidade: comunicação exclusiva com o backend.
   Nenhum outro módulo faz fetch diretamente.
   ============================================================ */

const TaskAPI = (() => {

  /**
   * Wrapper central para fetch.
   *
   * Trata três formatos de resposta do backend:
   *   204 No Content           → retorna null
   *   200 com corpo JSON       → retorna objeto parseado
   *   200 com corpo texto puro → retorna null
   *     (ex: DELETE retorna 200 + "Tarefa deletado com sucesso!" — texto, não JSON)
   *
   * @param {string} url
   * @param {RequestInit} options
   * @returns {Promise<any>}
   */
  async function _request(url, options = {}) {
    const defaultHeaders = { 'Content-Type': 'application/json' };
    const response = await fetch(url, {
      ...options,
      headers: { ...defaultHeaders, ...options.headers },
    });

    // Sem corpo (204) ou tamanho zero explícito
    if (response.status === 204 || response.headers.get('content-length') === '0') {
      return null;
    }

    // Lê como texto primeiro — evita SyntaxError em respostas não-JSON
    const text = await response.text();

    if (!text || text.trim() === '') return null;

    // Tenta parsear JSON; se falhar, mantém como string
    let data;
    try {
      data = JSON.parse(text);
    } catch {
      data = text; // ex: "Tarefa deletado com sucesso!"
    }

    // Erro HTTP: extrai mensagem legível do corpo
    if (!response.ok) {
      const msg = typeof data === 'string'
        ? data
        : data?.message ?? `Erro ${response.status}`;
      throw new Error(msg);
    }

    // String de sucesso (200 + texto puro) → sem objeto útil para retornar
    return typeof data === 'string' ? null : data;
  }

  /**
   * Lista todas as tarefas paginadas.
   * GET /tarefa?page=0&size=100
   * @returns {Promise<Task[]>}
   */
  async function fetchAll() {
    const url  = `${CONFIG.BASE_URL}?page=0&size=${CONFIG.PAGE_SIZE}`;
    const page = await _request(url);
    const content = page?.content ?? [];
    return content.map(CONFIG.fromApi);
  }

  /**
   * Cria uma nova tarefa.
   * POST /tarefa/registro
   * O backend força status=PENDENTE — não enviamos status aqui.
   * @param {string} title
   * @returns {Promise<Task>}
   */
  async function create(title) {
    const body = { titulo: title };
    const data = await _request(`${CONFIG.BASE_URL}/registro`, {
      method: 'POST',
      body:   JSON.stringify(body),
    });
    return CONFIG.fromApi(data);
  }

  /**
   * Atualiza uma tarefa existente.
   * PUT /tarefa/{tarefaId}
   *
   * Recebe a tarefa completa do cache (com title e done atuais),
   * aplica as mudanças e monta o body com titulo+status juntos.
   * Isso evita que o backend grave titulo=null quando só o status muda.
   *
   * @param {Task} currentTask — tarefa atual completa (do cache)
   * @param {{ done?: boolean }} changes — o que mudou
   * @returns {Promise<Task>}
   */
  async function update(currentTask, changes) {
    const merged = { ...currentTask, ...changes };
    const body   = CONFIG.toApi(merged);
    const data   = await _request(`${CONFIG.BASE_URL}/${currentTask.id}`, {
      method: 'PUT',
      body:   JSON.stringify(body),
    });
    return CONFIG.fromApi(data);
  }

  /**
   * Remove uma tarefa.
   * DELETE /tarefa/{tarefaId}
   * Retorna 200 + texto — tratado como sucesso silencioso.
   * @param {string} id — UUID
   * @returns {Promise<void>}
   */
  async function remove(id) {
    await _request(`${CONFIG.BASE_URL}/${id}`, { method: 'DELETE' });
  }

  return { fetchAll, create, update, remove };
})();

/* ============================================================
   3. TASKSTORE — Cache local do estado
   Responsabilidade: manter a lista em memória após cada fetch,
   evitando chamadas desnecessárias para filtros locais.
   ============================================================ */

const TaskStore = (() => {
  /** @type {Task[]} */
  let _tasks = [];

  function setAll(tasks) { _tasks = tasks; }

  /** Busca tarefa por ID no cache local. */
  function findById(id) { return _tasks.find(t => t.id === id); }

  /**
   * Retorna tarefas filtradas localmente (sem nova chamada à API).
   * @param {string} filter
   * @returns {Task[]}
   */
  function getFiltered(filter) {
    switch (filter) {
      case FILTER.PENDING: return _tasks.filter(t => !t.done);
      case FILTER.DONE:    return _tasks.filter(t =>  t.done);
      default:             return [..._tasks];
    }
  }

  function getCounts() {
    const done    = _tasks.filter(t => t.done).length;
    const pending = _tasks.length - done;
    return { pending, done, total: _tasks.length };
  }

  return { setAll, findById, getFiltered, getCounts };
})();

/* ============================================================
   4. TASKUI — Renderização e DOM
   Responsabilidade: criar/atualizar elementos visuais.
   Não contém lógica de negócio nem chamadas HTTP.
   ============================================================ */

const TaskUI = (() => {
  const el = {};

  function init() {
    el.form        = document.getElementById('task-form');
    el.input       = document.getElementById('task-input');
    el.formError   = document.getElementById('form-error');
    el.list        = document.getElementById('task-list');
    el.emptyState  = document.getElementById('empty-state');
    el.emptyMsg    = document.getElementById('empty-msg');
    el.summPending = document.getElementById('summary-pending');
    el.summDone    = document.getElementById('summary-done');
    el.clearBtn    = document.getElementById('clear-done-btn');
    el.filterBtns  = document.querySelectorAll('.filters__btn');
    el.loadingBar  = document.getElementById('loading-bar');
  }

  function renderList(tasks) {
    el.list.innerHTML = '';
    if (tasks.length === 0) {
      el.emptyState.hidden = false;
      return;
    }
    el.emptyState.hidden = true;
    const fragment = document.createDocumentFragment();
    tasks.forEach(task => fragment.appendChild(_createTaskElement(task)));
    el.list.appendChild(fragment);
  }

  function _createTaskElement(task) {
    const li = document.createElement('li');
    li.className  = `task-item${task.done ? ' task-item--done' : ''}`;
    li.dataset.id = task.id; // UUID string

    const checkbox = document.createElement('input');
    checkbox.type      = 'checkbox';
    checkbox.className = 'task-item__checkbox';
    checkbox.checked   = task.done;
    checkbox.setAttribute('aria-label',
      `Marcar "${task.title}" como ${task.done ? 'pendente' : 'concluída'}`);

    const content = document.createElement('div');
    content.className = 'task-item__content';

    const title = document.createElement('span');
    title.className   = 'task-item__title';
    title.textContent = task.title;
    content.appendChild(title);

    if (task.priority) {
      const badge = document.createElement('span');
      badge.className   = `task-item__badge task-item__badge--${task.priority}`;
      badge.textContent = _priorityLabel(task.priority);
      content.appendChild(badge);
    }

    const actions = document.createElement('div');
    actions.className = 'task-item__actions';

    const deleteBtn = document.createElement('button');
    deleteBtn.type      = 'button';
    deleteBtn.className = 'task-item__action-btn';
    deleteBtn.innerHTML = '✕';
    deleteBtn.setAttribute('aria-label', `Excluir tarefa "${task.title}"`);
    actions.appendChild(deleteBtn);

    li.appendChild(checkbox);
    li.appendChild(content);
    li.appendChild(actions);

    return li;
  }

  function updateSummary({ pending, done }) {
    el.summPending.textContent =
      `${pending} ${pending === 1 ? 'pendente' : 'pendentes'}`;
    el.summDone.textContent =
      `${done} ${done === 1 ? 'concluída' : 'concluídas'}`;
  }

  function setActiveFilter(activeFilter) {
    el.filterBtns.forEach(btn =>
      btn.classList.toggle('filters__btn--active', btn.dataset.filter === activeFilter));
  }

  function showError(msg) {
    el.formError.textContent = msg;
    el.input.classList.add('task-form__input--error');
  }

  function clearError() {
    el.formError.textContent = '';
    el.input.classList.remove('task-form__input--error');
  }

  function resetInput() {
    el.input.value = '';
    el.input.focus();
  }

  function setEmptyMessage(filter) {
    el.emptyMsg.textContent = EMPTY_MESSAGES[filter] ?? EMPTY_MESSAGES[FILTER.ALL];
  }

  function setLoading(visible) {
    if (el.loadingBar) el.loadingBar.hidden = !visible;
  }

  function setSubmitLoading(loading) {
    const btn = el.form.querySelector('.task-form__btn');
    if (!btn) return;
    btn.disabled = loading;
    btn.querySelector('.task-form__btn-label').textContent =
      loading ? 'Salvando...' : 'Adicionar';
  }

  function _priorityLabel(priority) {
    return { high: 'Alta', medium: 'Média', low: 'Baixa' }[priority] ?? '';
  }

  return {
    init, renderList, updateSummary, setActiveFilter,
    showError, clearError, resetInput, setEmptyMessage,
    setLoading, setSubmitLoading,
    getElements: () => el,
  };
})();

/* ============================================================
   5. TASKAPP — Orquestrador
   Responsabilidade: conectar TaskAPI ↔ TaskStore ↔ TaskUI.
   ============================================================ */

const TaskApp = (() => {
  let currentFilter = FILTER.ALL;

  async function init() {
    TaskUI.init();
    _bindEvents();
    await _loadAll();
  }

  function _bindEvents() {
    const el = TaskUI.getElements();
    el.form.addEventListener('submit',  _handleSubmit);
    el.input.addEventListener('input',  () => TaskUI.clearError());
    el.list.addEventListener('click',   _handleListClick);
    el.clearBtn.addEventListener('click', _handleClearDone);
    el.filterBtns.forEach(btn =>
      btn.addEventListener('click', () => _handleFilter(btn.dataset.filter)));
  }

  async function _loadAll() {
    TaskUI.setLoading(true);
    try {
      const tasks = await TaskAPI.fetchAll();
      TaskStore.setAll(tasks);
      _renderCurrent();
    } catch (err) {
      _handleApiError('Não foi possível carregar as tarefas.', err);
    } finally {
      TaskUI.setLoading(false);
    }
  }

  async function _handleSubmit(event) {
    event.preventDefault();
    const el    = TaskUI.getElements();
    const title = el.input.value.trim();

    if (!title) {
      TaskUI.showError('Digite o título da tarefa antes de adicionar.');
      el.input.focus();
      return;
    }

    TaskUI.setSubmitLoading(true);
    try {
      await TaskAPI.create(title);
      TaskUI.clearError();
      TaskUI.resetInput();
      await _loadAll();
    } catch (err) {
      if (err.message?.includes('JÁ EXISTENTE') || err.message?.includes('CONFLICT')) {
        TaskUI.showError('Já existe uma tarefa com esse título.');
      } else {
        _handleApiError('Erro ao criar tarefa. Tente novamente.', err);
      }
    } finally {
      TaskUI.setSubmitLoading(false);
    }
  }

  /**
   * Delegação de cliques na lista.
   *
   * Para o toggle:
   *   Busca a tarefa completa no cache (findById) antes de chamar update,
   *   garantindo que titulo sempre seja enviado junto com o novo status.
   */
  async function _handleListClick(event) {
    const item = event.target.closest('.task-item');
    if (!item) return;

    const id = item.dataset.id; // UUID string

    if (event.target.matches('.task-item__checkbox')) {
      const isDone      = event.target.checked;
      const currentTask = TaskStore.findById(id); // busca tarefa completa no cache

      if (!currentTask) return;

      try {
        await TaskAPI.update(currentTask, { done: isDone });
        await _loadAll();
      } catch (err) {
        event.target.checked = !isDone; // reverte checkbox se API falhar
        _handleApiError('Erro ao atualizar status da tarefa.', err);
      }
      return;
    }

    if (event.target.closest('.task-item__action-btn')) {
      try {
        await TaskAPI.remove(id);
        await _loadAll();
      } catch (err) {
        _handleApiError('Erro ao excluir tarefa.', err);
      }
    }
  }

  function _handleFilter(filter) {
    currentFilter = filter;
    TaskUI.setActiveFilter(filter);
    TaskUI.setEmptyMessage(filter);
    _renderCurrent();
  }

  async function _handleClearDone() {
    const done = TaskStore.getFiltered(FILTER.DONE);
    if (done.length === 0) return;

    TaskUI.setLoading(true);
    try {
      await Promise.all(done.map(t => TaskAPI.remove(t.id)));
      await _loadAll();
    } catch (err) {
      _handleApiError('Erro ao remover tarefas concluídas.', err);
    } finally {
      TaskUI.setLoading(false);
    }
  }

  function _renderCurrent() {
    const filtered = TaskStore.getFiltered(currentFilter);
    const counts   = TaskStore.getCounts();
    TaskUI.renderList(filtered);
    TaskUI.updateSummary(counts);
    TaskUI.setEmptyMessage(currentFilter);
  }

  function _handleApiError(userMsg, err) {
    console.error('[TaskApp]', userMsg, err);
    TaskUI.showError(userMsg);
  }

  return { init };
})();

/* ============================================================
   INICIALIZAÇÃO
   ============================================================ */
document.addEventListener('DOMContentLoaded', () => TaskApp.init());
