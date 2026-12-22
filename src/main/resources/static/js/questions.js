(function () {
    const role = document.body.dataset.role;
    const isAdmin = role === 'ADMIN';
    const OPTION_KEYS = ['A', 'B', 'C', 'D'];

    const state = { pageNum: 1, pageSize: 8, tag: '', keyword: '', editingId: null, list: [] };

    const tbody = document.getElementById('questionTbody');
    const pager = document.getElementById('pager');
    const filterForm = document.getElementById('filterForm');
    const filterTag = document.getElementById('filterTag');
    const filterKeyword = document.getElementById('filterKeyword');
    const resetBtn = document.getElementById('resetBtn');
    const addBtn = document.getElementById('addBtn');
    const batchDeleteBtn = document.getElementById('batchDeleteBtn');
    const checkAll = document.getElementById('checkAll');

    const formModalTitle = document.getElementById('formModalTitle');
    const questionForm = document.getElementById('questionForm');
    const qCode = document.getElementById('qCode');
    const qTag = document.getElementById('qTag');
    const qTitle = document.getElementById('qTitle');
    const qScore = document.getElementById('qScore');
    const qAnswer = document.getElementById('qAnswer');
    const qAnalysis = document.getElementById('qAnalysis');
    const qOption = {
        A: document.getElementById('qOptionA'),
        B: document.getElementById('qOptionB'),
        C: document.getElementById('qOptionC'),
        D: document.getElementById('qOptionD')
    };
    const questionFormError = document.getElementById('questionFormError');
    const saveQuestionBtn = document.getElementById('saveQuestionBtn');
    const detailBody = document.getElementById('detailBody');

    init();

    async function init() {
        bindEvents();
        await loadTags();
        await loadList(1);
    }

    function bindEvents() {
        filterForm.addEventListener('submit', function (event) {
            event.preventDefault();
            state.tag = filterTag.value;
            state.keyword = filterKeyword.value.trim();
            loadList(1);
        });
        resetBtn.addEventListener('click', function () {
            filterTag.value = '';
            filterKeyword.value = '';
            state.tag = '';
            state.keyword = '';
            loadList(1);
        });
        if (addBtn) {
            addBtn.addEventListener('click', function () {
                openForm(null);
            });
        }
        if (batchDeleteBtn) {
            batchDeleteBtn.addEventListener('click', batchDelete);
        }
        if (checkAll) {
            checkAll.addEventListener('change', function () {
                tbody.querySelectorAll('.row-check').forEach(function (box) {
                    box.checked = checkAll.checked;
                });
            });
        }
        tbody.addEventListener('click', function (event) {
            const btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            const id = Number(btn.getAttribute('data-id'));
            const action = btn.getAttribute('data-action');
            if (action === 'view') {
                openDetail(id);
            } else if (action === 'edit') {
                openForm(id);
            } else if (action === 'delete') {
                removeQuestion(id);
            }
        });
        questionForm.addEventListener('submit', function (event) {
            event.preventDefault();
            saveQuestion();
        });
    }

    async function loadTags() {
        try {
            const tags = await App.request('/api/tags');
            const options = tags.map(function (t) {
                return '<option value="' + App.escapeHtml(t.tagName) + '">' + App.escapeHtml(t.tagName) + '</option>';
            }).join('');
            filterTag.innerHTML = '<option value="">全部知识点</option>' + options;
            qTag.innerHTML = options || '<option value="">请先在知识点管理中维护知识点</option>';
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    async function loadList(pageNum) {
        state.pageNum = pageNum;
        const params = new URLSearchParams({
            pageNum: String(state.pageNum),
            pageSize: String(state.pageSize)
        });
        if (state.tag) {
            params.set('tag', state.tag);
        }
        if (state.keyword) {
            params.set('keyword', state.keyword);
        }
        try {
            const data = await App.request('/api/questions?' + params.toString());
            state.list = data.list || [];
            renderTable();
            App.renderPager(pager, data, loadList);
            if (checkAll) {
                checkAll.checked = false;
            }
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function renderTable() {
        if (!state.list.length) {
            tbody.innerHTML = '<tr><td colspan="' + (isAdmin ? 6 : 5) + '" class="empty-cell">暂无题目数据</td></tr>';
            return;
        }
        tbody.innerHTML = state.list.map(function (q) {
            const check = isAdmin
                ? '<td><input type="checkbox" class="row-check" value="' + q.id + '"></td>' : '';
            const actions = '<button type="button" class="btn-link" data-action="view" data-id="' + q.id + '">查看</button>' +
                (isAdmin
                    ? '<button type="button" class="btn-link" data-action="edit" data-id="' + q.id + '">编辑</button>' +
                      '<button type="button" class="btn-link danger" data-action="delete" data-id="' + q.id + '">删除</button>'
                    : '');
            return '<tr>' +
                check +
                '<td class="nowrap">' + App.escapeHtml(q.questionCode) + '</td>' +
                '<td><span class="badge badge-blue">' + App.escapeHtml(q.knowledgeTag) + '</span></td>' +
                '<td><div class="text-clamp" title="' + App.escapeHtml(q.title) + '">' + App.escapeHtml(q.title) + '</div></td>' +
                '<td>' + (q.score == null ? '-' : q.score) + '</td>' +
                '<td class="col-actions">' + actions + '</td>' +
                '</tr>';
        }).join('');
    }

    function showFormError(message) {
        questionFormError.textContent = message;
        questionFormError.hidden = false;
    }

    function clearFormError() {
        questionFormError.hidden = true;
        questionFormError.textContent = '';
    }

    async function openForm(id) {
        clearFormError();
        if (!id) {
            state.editingId = null;
            formModalTitle.textContent = '新增题目';
            qCode.value = '';
            if (qTag.options.length) {
                qTag.selectedIndex = 0;
            }
            qTitle.value = '';
            OPTION_KEYS.forEach(function (key) {
                qOption[key].value = '';
            });
            qAnswer.value = '';
            qAnalysis.value = '';
            qScore.value = '10';
            App.openModal('formModal');
            return;
        }
        try {
            const q = await App.request('/api/questions/' + id);
            state.editingId = id;
            formModalTitle.textContent = '编辑题目';
            qCode.value = q.questionCode || '';
            qTag.value = q.knowledgeTag || '';
            qTitle.value = q.title || '';
            const options = q.options || {};
            OPTION_KEYS.forEach(function (key) {
                qOption[key].value = options[key] || '';
            });
            qAnswer.value = q.correctAnswer || '';
            qAnalysis.value = q.analysis || '';
            qScore.value = q.score == null ? '10' : String(q.score);
            App.openModal('formModal');
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function buildPayload() {
        const payload = {
            questionCode: qCode.value.trim(),
            knowledgeTag: qTag.value,
            title: qTitle.value.trim(),
            options: {},
            correctAnswer: qAnswer.value,
            analysis: qAnalysis.value.trim(),
            score: Number(qScore.value)
        };
        OPTION_KEYS.forEach(function (key) {
            payload.options[key] = qOption[key].value.trim();
        });
        if (!payload.questionCode) {
            return { error: '请输入题目编号' };
        }
        if (payload.questionCode.length > 40) {
            return { error: '题目编号不能超过 40 个字符' };
        }
        if (!payload.knowledgeTag) {
            return { error: '请选择知识点；若下拉框为空，请先在知识点管理中维护知识点' };
        }
        if (!payload.title) {
            return { error: '请输入题干' };
        }
        if (payload.title.length > 500) {
            return { error: '题干不能超过 500 个字符' };
        }
        for (let i = 0; i < OPTION_KEYS.length; i++) {
            const key = OPTION_KEYS[i];
            if (!payload.options[key]) {
                return { error: '请填写选项 ' + key };
            }
        }
        if (OPTION_KEYS.indexOf(payload.correctAnswer) === -1) {
            return { error: '请选择正确答案' };
        }
        if (payload.analysis.length > 1000) {
            return { error: '答案解析不能超过 1000 个字符' };
        }
        if (!qScore.value || !Number.isInteger(payload.score) || payload.score < 1 || payload.score > 100) {
            return { error: '分值必须为 1 到 100 的整数' };
        }
        return { payload: payload };
    }

    async function saveQuestion() {
        clearFormError();
        const result = buildPayload();
        if (result.error) {
            showFormError(result.error);
            return;
        }
        const editingId = state.editingId;
        saveQuestionBtn.disabled = true;
        saveQuestionBtn.textContent = '保存中...';
        try {
            if (editingId) {
                await App.request('/api/questions/' + editingId, { method: 'PUT', body: result.payload });
                App.toast('题目已更新', 'success');
            } else {
                await App.request('/api/questions', { method: 'POST', body: result.payload });
                App.toast('题目已新增', 'success');
            }
            App.closeModal('formModal');
            await loadList(editingId ? state.pageNum : 1);
        } catch (err) {
            showFormError(err.message);
        } finally {
            saveQuestionBtn.disabled = false;
            saveQuestionBtn.textContent = '保存';
        }
    }

    async function removeQuestion(id) {
        if (!window.confirm('确定删除该题目吗？删除后题库中将不再显示。')) {
            return;
        }
        try {
            await App.request('/api/questions/' + id, { method: 'DELETE' });
            App.toast('题目已删除', 'success');
            await loadList(state.pageNum);
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    async function batchDelete() {
        const ids = Array.from(tbody.querySelectorAll('.row-check:checked')).map(function (box) {
            return Number(box.value);
        });
        if (!ids.length) {
            App.toast('请先勾选要删除的题目', 'error');
            return;
        }
        if (!window.confirm('确定删除选中的 ' + ids.length + ' 道题目吗？')) {
            return;
        }
        try {
            const count = await App.request('/api/questions/batch', { method: 'DELETE', body: { ids: ids } });
            App.toast('已删除 ' + count + ' 道题目', 'success');
            await loadList(state.pageNum);
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    async function openDetail(id) {
        try {
            const q = await App.request('/api/questions/' + id);
            const options = q.options || {};
            const optionHtml = OPTION_KEYS.map(function (key) {
                const cls = key === q.correctAnswer ? ' correct' : '';
                return '<div class="option-item readonly' + cls + '">' +
                    '<span class="option-key">' + key + '.</span>' +
                    '<span>' + App.escapeHtml(options[key] || '') + '</span>' +
                    '</div>';
            }).join('');
            detailBody.innerHTML =
                '<div class="detail-grid">' +
                '<div><div class="label">题目编号</div><div>' + App.escapeHtml(q.questionCode) + '</div></div>' +
                '<div><div class="label">知识点</div><div>' + App.escapeHtml(q.knowledgeTag) + '</div></div>' +
                '<div><div class="label">分值</div><div>' + (q.score == null ? '-' : q.score) + ' 分</div></div>' +
                '<div><div class="label">正确答案</div><div>' + App.escapeHtml(q.correctAnswer) + '</div></div>' +
                '</div>' +
                '<div class="mt-12"><div class="label text-muted">题干</div>' +
                '<div class="question-title" style="margin-top:4px">' + App.escapeHtml(q.title) + '</div></div>' +
                '<div class="option-list">' + optionHtml + '</div>' +
                '<div class="analysis-box"><strong>解析：</strong>' + App.escapeHtml(q.analysis || '暂无解析') + '</div>';
            App.openModal('detailModal');
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }
})();
