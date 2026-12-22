(function () {
    const OPTION_KEYS = ['A', 'B', 'C', 'D'];
    const state = { pageNum: 1, pageSize: 8, status: '', tag: '', keyword: '', list: [] };

    const filterForm = document.getElementById('filterForm');
    const filterStatus = document.getElementById('filterStatus');
    const filterTag = document.getElementById('filterTag');
    const filterKeyword = document.getElementById('filterKeyword');
    const resetBtn = document.getElementById('resetBtn');
    const tbody = document.getElementById('wrongTbody');
    const pager = document.getElementById('pager');
    const wrongDetailBody = document.getElementById('wrongDetailBody');

    init();

    async function init() {
        bindEvents();
        await loadTags();
        await loadList(1);
    }

    function bindEvents() {
        filterForm.addEventListener('submit', function (event) {
            event.preventDefault();
            state.status = filterStatus.value;
            state.tag = filterTag.value;
            state.keyword = filterKeyword.value.trim();
            loadList(1);
        });
        resetBtn.addEventListener('click', function () {
            filterStatus.value = '';
            filterTag.value = '';
            filterKeyword.value = '';
            state.status = '';
            state.tag = '';
            state.keyword = '';
            loadList(1);
        });
        tbody.addEventListener('click', function (event) {
            const btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            const id = Number(btn.getAttribute('data-id'));
            if (btn.getAttribute('data-action') === 'view') {
                openDetail(id);
            } else if (btn.getAttribute('data-action') === 'master') {
                masterWrong(id);
            }
        });
    }

    async function loadTags() {
        try {
            const tags = await App.request('/api/tags');
            const options = tags.map(function (tag) {
                return '<option value="' + App.escapeHtml(tag.tagName) + '">' + App.escapeHtml(tag.tagName) + '</option>';
            }).join('');
            filterTag.innerHTML = '<option value="">全部知识点</option>' + options;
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
        if (state.status) {
            params.set('status', state.status);
        }
        if (state.tag) {
            params.set('tag', state.tag);
        }
        if (state.keyword) {
            params.set('keyword', state.keyword);
        }
        try {
            const data = await App.request('/api/wrong-questions?' + params.toString());
            state.list = data.list || [];
            renderTable();
            App.renderPager(pager, data, loadList);
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function renderTable() {
        if (!state.list.length) {
            tbody.innerHTML = '<tr><td colspan="8" class="empty-cell">暂无错题数据</td></tr>';
            return;
        }
        tbody.innerHTML = state.list.map(function (item) {
            const masterBtn = item.status === 'UNRESOLVED'
                ? '<button type="button" class="btn-link" data-action="master" data-id="' + item.id + '">标记已掌握</button>'
                : '';
            return '<tr>' +
                '<td><span class="badge badge-blue">' + App.escapeHtml(item.knowledgeTag) + '</span></td>' +
                '<td><div class="text-clamp" title="' + App.escapeHtml(item.title) + '">' + App.escapeHtml(item.title) + '</div></td>' +
                '<td>' + App.escapeHtml(item.lastWrongAnswer || '未作答') + '</td>' +
                '<td>' + App.escapeHtml(item.correctAnswer || '-') + '</td>' +
                '<td>' + (item.wrongCount == null ? 0 : item.wrongCount) + '</td>' +
                '<td>' + App.wrongStatusBadge(item.status) + '</td>' +
                '<td class="nowrap">' + App.formatDateTime(item.updateTime) + '</td>' +
                '<td class="col-actions">' +
                '<button type="button" class="btn-link" data-action="view" data-id="' + item.id + '">查看解析</button>' +
                masterBtn +
                '</td>' +
                '</tr>';
        }).join('');
    }

    function openDetail(id) {
        const item = state.list.find(function (row) {
            return row.id === id;
        });
        if (!item) {
            App.toast('错题不存在，请刷新页面', 'error');
            return;
        }
        const options = item.options || {};
        const optionHtml = OPTION_KEYS.map(function (key) {
            const cls = key === item.correctAnswer ? ' correct' : '';
            return '<div class="option-item readonly' + cls + '">' +
                '<span class="option-key">' + key + '.</span>' +
                '<span>' + App.escapeHtml(options[key] || '') + '</span></div>';
        }).join('');
        wrongDetailBody.innerHTML =
            '<div class="detail-grid">' +
            '<div><div class="label">题目编号</div><div>' + App.escapeHtml(item.questionCode || '-') + '</div></div>' +
            '<div><div class="label">知识点</div><div>' + App.escapeHtml(item.knowledgeTag) + '</div></div>' +
            '<div><div class="label">我的答案</div><div>' + App.escapeHtml(item.lastWrongAnswer || '未作答') + '</div></div>' +
            '<div><div class="label">正确答案</div><div>' + App.escapeHtml(item.correctAnswer || '-') + '</div></div>' +
            '<div><div class="label">错误次数</div><div>' + (item.wrongCount == null ? 0 : item.wrongCount) + ' 次</div></div>' +
            '<div><div class="label">掌握状态</div><div>' + App.wrongStatusBadge(item.status) + '</div></div>' +
            '</div>' +
            '<div class="mt-12"><div class="label text-muted">题干</div>' +
            '<div class="question-title" style="margin-top:4px">' + App.escapeHtml(item.title) + '</div></div>' +
            '<div class="option-list">' + optionHtml + '</div>' +
            '<div class="analysis-box"><strong>解析：</strong>' + App.escapeHtml(item.analysis || '暂无解析') + '</div>';
        App.openModal('wrongDetailModal');
    }

    async function masterWrong(id) {
        if (!window.confirm('确认已经掌握该题吗？标记后可在“已掌握”筛选中查看。')) {
            return;
        }
        try {
            await App.request('/api/wrong-questions/' + id + '/master', { method: 'PUT' });
            App.toast('已标记为已掌握', 'success');
            await loadList(state.pageNum);
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }
})();
