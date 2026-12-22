(function () {
    const form = document.getElementById('composeForm');
    const titleInput = document.getElementById('practiceTitle');
    const durationInput = document.getElementById('durationMinutes');
    const composeTag = document.getElementById('composeTag');
    const composeCount = document.getElementById('composeCount');
    const randomPanel = document.getElementById('randomPanel');
    const manualPanel = document.getElementById('manualPanel');
    const pickKeyword = document.getElementById('pickKeyword');
    const pickList = document.getElementById('pickList');
    const pickCount = document.getElementById('pickCount');
    const composeError = document.getElementById('composeError');
    const composeBtn = document.getElementById('composeBtn');
    const resetBtn = document.getElementById('resetComposeBtn');
    const modeRadios = Array.from(document.querySelectorAll('input[name="composeMode"]'));

    let allQuestions = [];

    init();

    async function init() {
        bindEvents();
        await Promise.all([loadTags(), loadQuestions()]);
    }

    function bindEvents() {
        modeRadios.forEach(function (radio) {
            radio.addEventListener('change', updateMode);
        });
        pickList.addEventListener('change', function (event) {
            if (event.target.classList.contains('pick-check')) {
                updatePickCount();
            }
        });
        pickKeyword.addEventListener('input', renderPickList);
        form.addEventListener('submit', function (event) {
            event.preventDefault();
            submitCompose();
        });
        resetBtn.addEventListener('click', resetForm);
    }

    function currentMode() {
        const checked = modeRadios.find(function (radio) {
            return radio.checked;
        });
        return checked ? checked.value : 'random';
    }

    function updateMode() {
        const mode = currentMode();
        randomPanel.hidden = mode !== 'random';
        manualPanel.hidden = mode !== 'manual';
        clearError();
    }

    async function loadTags() {
        try {
            const tags = await App.request('/api/tags');
            const options = tags.map(function (tag) {
                return '<option value="' + App.escapeHtml(tag.tagName) + '">' + App.escapeHtml(tag.tagName) + '</option>';
            }).join('');
            composeTag.innerHTML = options || '<option value="">暂无知识点</option>';
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    async function loadQuestions() {
        try {
            const data = await App.request('/api/questions?pageNum=1&pageSize=100');
            allQuestions = data.list || [];
            renderPickList();
        } catch (err) {
            pickList.innerHTML = '<div class="empty-cell text-muted">题目加载失败</div>';
            App.toast(err.message, 'error');
        }
    }

    function renderPickList() {
        const keyword = pickKeyword.value.trim().toLowerCase();
        const checkedIds = new Set(getCheckedIds());
        const list = allQuestions.filter(function (q) {
            if (!keyword) {
                return true;
            }
            return (q.questionCode || '').toLowerCase().indexOf(keyword) !== -1 ||
                (q.title || '').toLowerCase().indexOf(keyword) !== -1 ||
                (q.knowledgeTag || '').toLowerCase().indexOf(keyword) !== -1;
        });
        if (!list.length) {
            pickList.innerHTML = '<div class="empty-cell text-muted">没有符合条件的题目</div>';
            return;
        }
        pickList.innerHTML = list.map(function (q) {
            const checked = checkedIds.has(q.id) ? ' checked' : '';
            return '<label class="pick-item">' +
                '<input type="checkbox" class="pick-check" value="' + q.id + '"' + checked + '>' +
                '<span>' +
                '<span class="badge badge-blue">' + App.escapeHtml(q.knowledgeTag) + '</span> ' +
                App.escapeHtml(q.questionCode) + ' ' + App.escapeHtml(q.title) +
                '<div class="pick-meta">' + (q.score == null ? 0 : q.score) + ' 分</div>' +
                '</span>' +
                '</label>';
        }).join('');
        updatePickCount();
    }

    function getCheckedIds() {
        return Array.from(pickList.querySelectorAll('.pick-check:checked')).map(function (box) {
            return Number(box.value);
        });
    }

    function updatePickCount() {
        pickCount.textContent = getCheckedIds().length + ' 题';
    }

    function showError(message) {
        composeError.textContent = message;
        composeError.hidden = false;
    }

    function clearError() {
        composeError.hidden = true;
        composeError.textContent = '';
    }

    function resetForm() {
        titleInput.value = '';
        durationInput.value = '10';
        composeCount.value = '5';
        pickKeyword.value = '';
        modeRadios.forEach(function (radio) {
            radio.checked = radio.value === 'random';
        });
        if (composeTag.options.length) {
            composeTag.selectedIndex = 0;
        }
        renderPickList();
        updateMode();
        clearError();
    }

    async function submitCompose() {
        clearError();
        const mode = currentMode();
        const title = titleInput.value.trim();
        const durationText = durationInput.value;
        const durationMinutes = Number(durationText);

        if (title.length > 100) {
            showError('练习名称不能超过 100 个字符');
            return;
        }
        if (durationText === '' || !Number.isInteger(durationMinutes) || durationMinutes < 1 || durationMinutes > 180) {
            showError('限时时长必须为 1 到 180 分钟的整数');
            return;
        }

        let payload;
        if (mode === 'random') {
            const countText = composeCount.value;
            const count = Number(countText);
            if (!composeTag.value) {
                showError('请选择知识点；若下拉框为空，请先维护知识点与题目');
                return;
            }
            if (countText === '' || !Number.isInteger(count) || count < 1 || count > 50) {
                showError('抽题数量必须为 1 到 50 的整数');
                return;
            }
            payload = {
                title: title,
                knowledgeTag: composeTag.value,
                count: count,
                durationMinutes: durationMinutes
            };
        } else {
            const ids = getCheckedIds();
            if (!ids.length) {
                showError('请至少勾选一道题目');
                return;
            }
            payload = {
                title: title,
                questionIds: ids,
                durationMinutes: durationMinutes
            };
        }

        composeBtn.disabled = true;
        composeBtn.textContent = '生成中...';
        try {
            const detail = await App.request('/api/practices', { method: 'POST', body: payload });
            App.toast('组卷成功，正在进入练习详情', 'success');
            location.href = '/practices/' + detail.id;
        } catch (err) {
            showError(err.message);
            composeBtn.disabled = false;
            composeBtn.textContent = '生成练习单';
        }
    }
})();
