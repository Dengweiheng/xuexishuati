(function () {
    const role = document.body.dataset.role;
    const isAdmin = role === 'ADMIN';

    const state = { list: [], editingId: null };

    const tbody = document.getElementById('tagTbody');
    const addTagBtn = document.getElementById('addTagBtn');
    const tagModalTitle = document.getElementById('tagModalTitle');
    const tagForm = document.getElementById('tagForm');
    const tagName = document.getElementById('tagName');
    const tagDescription = document.getElementById('tagDescription');
    const tagSortNo = document.getElementById('tagSortNo');
    const tagFormError = document.getElementById('tagFormError');
    const saveTagBtn = document.getElementById('saveTagBtn');

    init();

    async function init() {
        bindEvents();
        await loadTags();
    }

    function bindEvents() {
        if (addTagBtn) {
            addTagBtn.addEventListener('click', function () {
                openForm(null);
            });
        }
        tbody.addEventListener('click', function (event) {
            const btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            const id = Number(btn.getAttribute('data-id'));
            if (btn.getAttribute('data-action') === 'edit') {
                openForm(id);
            } else if (btn.getAttribute('data-action') === 'delete') {
                removeTag(id);
            }
        });
        tagForm.addEventListener('submit', function (event) {
            event.preventDefault();
            saveTag();
        });
    }

    async function loadTags() {
        try {
            state.list = await App.request('/api/tags');
            renderTable();
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function renderTable() {
        if (!state.list.length) {
            tbody.innerHTML = '<tr><td colspan="' + (isAdmin ? 6 : 5) + '" class="empty-cell">暂无知识点数据</td></tr>';
            return;
        }
        tbody.innerHTML = state.list.map(function (tag) {
            const actions = isAdmin
                ? '<td class="col-actions">' +
                  '<button type="button" class="btn-link" data-action="edit" data-id="' + tag.id + '">编辑</button>' +
                  '<button type="button" class="btn-link danger" data-action="delete" data-id="' + tag.id + '">删除</button>' +
                  '</td>'
                : '';
            return '<tr>' +
                '<td>' + (tag.sortNo == null ? '-' : tag.sortNo) + '</td>' +
                '<td><span class="badge badge-blue">' + App.escapeHtml(tag.tagName) + '</span></td>' +
                '<td>' + App.escapeHtml(tag.description || '-') + '</td>' +
                '<td class="nowrap">' + App.formatDateTime(tag.createTime) + '</td>' +
                '<td class="nowrap">' + App.formatDateTime(tag.updateTime) + '</td>' +
                actions +
                '</tr>';
        }).join('');
    }

    function showFormError(message) {
        tagFormError.textContent = message;
        tagFormError.hidden = false;
    }

    function clearFormError() {
        tagFormError.hidden = true;
        tagFormError.textContent = '';
    }

    function openForm(id) {
        clearFormError();
        if (!id) {
            state.editingId = null;
            tagModalTitle.textContent = '新增知识点';
            tagName.value = '';
            tagDescription.value = '';
            const maxSort = state.list.reduce(function (max, tag) {
                return Math.max(max, tag.sortNo || 0);
            }, 0);
            tagSortNo.value = String(maxSort + 1);
            App.openModal('tagModal');
            return;
        }
        const tag = state.list.find(function (item) {
            return item.id === id;
        });
        if (!tag) {
            App.toast('知识点不存在，请刷新页面', 'error');
            return;
        }
        state.editingId = id;
        tagModalTitle.textContent = '编辑知识点';
        tagName.value = tag.tagName || '';
        tagDescription.value = tag.description || '';
        tagSortNo.value = tag.sortNo == null ? '0' : String(tag.sortNo);
        App.openModal('tagModal');
    }

    async function saveTag() {
        clearFormError();
        const payload = {
            tagName: tagName.value.trim(),
            description: tagDescription.value.trim(),
            sortNo: Number(tagSortNo.value)
        };
        if (!payload.tagName) {
            showFormError('请输入知识点名称');
            return;
        }
        if (payload.tagName.length > 50) {
            showFormError('知识点名称不能超过 50 个字符');
            return;
        }
        if (payload.description.length > 200) {
            showFormError('说明不能超过 200 个字符');
            return;
        }
        if (tagSortNo.value === '' || !Number.isInteger(payload.sortNo) || payload.sortNo < 0 || payload.sortNo > 9999) {
            showFormError('排序号必须为 0 到 9999 的整数');
            return;
        }
        const editingId = state.editingId;
        saveTagBtn.disabled = true;
        saveTagBtn.textContent = '保存中...';
        try {
            if (editingId) {
                await App.request('/api/tags/' + editingId, { method: 'PUT', body: payload });
                App.toast('知识点已更新', 'success');
            } else {
                await App.request('/api/tags', { method: 'POST', body: payload });
                App.toast('知识点已新增', 'success');
            }
            App.closeModal('tagModal');
            await loadTags();
        } catch (err) {
            showFormError(err.message);
        } finally {
            saveTagBtn.disabled = false;
            saveTagBtn.textContent = '保存';
        }
    }

    async function removeTag(id) {
        if (!window.confirm('确定删除该知识点吗？')) {
            return;
        }
        try {
            await App.request('/api/tags/' + id, { method: 'DELETE' });
            App.toast('知识点已删除', 'success');
            await loadTags();
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }
})();
