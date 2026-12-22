(function () {
    const state = { pageNum: 1, pageSize: 8, status: '', startTime: '', endTime: '', keyword: '' };

    const filterForm = document.getElementById('filterForm');
    const filterStatus = document.getElementById('filterStatus');
    const filterStart = document.getElementById('filterStart');
    const filterEnd = document.getElementById('filterEnd');
    const filterKeyword = document.getElementById('filterKeyword');
    const resetBtn = document.getElementById('resetBtn');
    const tbody = document.getElementById('recordTbody');
    const pager = document.getElementById('pager');

    init();

    function init() {
        bindEvents();
        loadList(1);
    }

    function bindEvents() {
        filterForm.addEventListener('submit', function (event) {
            event.preventDefault();
            const start = filterStart.value;
            const end = filterEnd.value;
            if (start && end && start > end) {
                App.toast('开始日期不能晚于结束日期', 'error');
                return;
            }
            state.status = filterStatus.value;
            state.startTime = start;
            state.endTime = end;
            state.keyword = filterKeyword.value.trim();
            loadList(1);
        });
        resetBtn.addEventListener('click', function () {
            filterStatus.value = '';
            filterStart.value = '';
            filterEnd.value = '';
            filterKeyword.value = '';
            state.status = '';
            state.startTime = '';
            state.endTime = '';
            state.keyword = '';
            loadList(1);
        });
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
        if (state.startTime) {
            params.set('startTime', state.startTime);
        }
        if (state.endTime) {
            params.set('endTime', state.endTime);
        }
        if (state.keyword) {
            params.set('keyword', state.keyword);
        }
        try {
            const data = await App.request('/api/practices?' + params.toString());
            renderTable(data.list || []);
            App.renderPager(pager, data, loadList);
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function renderTable(list) {
        if (!list.length) {
            tbody.innerHTML = '<tr><td colspan="9" class="empty-cell">暂无练习记录</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(function (record) {
            const score = record.status === 'GRADED'
                ? record.userScore + ' / ' + record.totalScore
                : '-';
            return '<tr>' +
                '<td class="nowrap">' + App.escapeHtml(record.practiceNo) + '</td>' +
                '<td>' + App.escapeHtml(record.title) + '</td>' +
                '<td><span class="badge badge-blue">' + App.escapeHtml(record.knowledgeTag) + '</span></td>' +
                '<td>' + (record.totalCount == null ? '-' : record.totalCount) + '</td>' +
                '<td>' + score + '</td>' +
                '<td>' + App.statusBadge(record.status) + '</td>' +
                '<td class="nowrap">' + App.formatDateTime(record.createTime) + '</td>' +
                '<td class="nowrap">' + App.formatDateTime(record.submitTime) + '</td>' +
                '<td class="col-actions"><a class="btn-link" href="/practices/' + record.id + '">查看</a></td>' +
                '</tr>';
        }).join('');
    }
})();
