/* 公共前端脚本：接口请求、提示、分页、格式化与退出登录 */
(function () {
    const STATUS_TEXT = {
        NOT_STARTED: '未开始',
        DOING: '答题中',
        SUBMITTED: '已提交',
        GRADED: '已批改',
        EXPIRED: '已过期'
    };

    const STATUS_CLASS = {
        NOT_STARTED: 'badge-gray',
        DOING: 'badge-blue',
        SUBMITTED: 'badge-orange',
        GRADED: 'badge-green',
        EXPIRED: 'badge-red'
    };

    const WRONG_STATUS_TEXT = {
        UNRESOLVED: '未掌握',
        MASTERED: '已掌握'
    };

    const ROLE_TEXT = {
        ADMIN: '管理员',
        STUDENT: '学员',
        REVIEWER: '教研审核员'
    };

    async function request(url, options) {
        const opts = Object.assign({ credentials: 'same-origin', headers: {} }, options || {});
        if (opts.body !== undefined && opts.body !== null && typeof opts.body !== 'string') {
            opts.headers['Content-Type'] = 'application/json';
            opts.body = JSON.stringify(opts.body);
        }
        let resp;
        try {
            resp = await fetch(url, opts);
        } catch (e) {
            throw new Error('网络异常，请检查服务是否可用');
        }
        let payload = null;
        try {
            payload = await resp.json();
        } catch (e) {
            payload = null;
        }
        if (resp.status === 401) {
            if (!location.pathname.startsWith('/login')) {
                const target = location.pathname + location.search;
                location.href = '/login?redirect=' + encodeURIComponent(target);
            }
            throw new Error((payload && payload.message) || '未登录或登录已过期');
        }
        if (!resp.ok || !payload || payload.code !== 200) {
            const message = (payload && payload.message) || ('请求失败（HTTP ' + resp.status + '）');
            throw new Error(message);
        }
        return payload.data;
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) {
            return '';
        }
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function formatDateTime(value) {
        if (!value) {
            return '-';
        }
        return String(value).replace('T', ' ').slice(0, 19);
    }

    function parseDateTime(value) {
        if (!value) {
            return null;
        }
        const date = new Date(String(value).replace(' ', 'T'));
        return isNaN(date.getTime()) ? null : date;
    }

    function statusText(status) {
        return STATUS_TEXT[status] || status || '-';
    }

    function statusBadge(status) {
        const cls = STATUS_CLASS[status] || 'badge-gray';
        return '<span class="badge ' + cls + '">' + escapeHtml(statusText(status)) + '</span>';
    }

    function wrongStatusBadge(status) {
        const cls = status === 'MASTERED' ? 'badge-green' : 'badge-orange';
        return '<span class="badge ' + cls + '">' + escapeHtml(WRONG_STATUS_TEXT[status] || status || '-') + '</span>';
    }

    function roleText(role) {
        return ROLE_TEXT[role] || role || '-';
    }

    function toast(message, type) {
        let container = document.getElementById('toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'toast-container';
            document.body.appendChild(container);
        }
        const el = document.createElement('div');
        el.className = 'toast' + (type ? ' ' + type : '');
        el.textContent = message;
        container.appendChild(el);
        setTimeout(function () {
            el.remove();
        }, 2600);
    }

    function openModal(id) {
        const el = document.getElementById(id);
        if (el) {
            el.hidden = false;
        }
    }

    function closeModal(id) {
        const el = document.getElementById(id);
        if (el) {
            el.hidden = true;
        }
    }

    function renderPager(el, pageData, onChange) {
        if (!el) {
            return;
        }
        const pageNum = pageData.pageNum || 1;
        const pages = Math.max(pageData.pages || 1, 1);
        const total = pageData.total || 0;
        el.innerHTML =
            '<span class="pager-info">共 ' + total + ' 条，第 ' + pageNum + ' / ' + pages + ' 页</span>' +
            '<button type="button" class="btn btn-light btn-sm" data-page="' + (pageNum - 1) + '"' +
            (pageNum <= 1 ? ' disabled' : '') + '>上一页</button>' +
            '<button type="button" class="btn btn-light btn-sm" data-page="' + (pageNum + 1) + '"' +
            (pageNum >= pages ? ' disabled' : '') + '>下一页</button>';
        el.querySelectorAll('button[data-page]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                onChange(Number(btn.getAttribute('data-page')));
            });
        });
    }

    function bindMaskClose() {
        document.querySelectorAll('.modal-mask').forEach(function (mask) {
            mask.addEventListener('click', function (event) {
                if (event.target === mask) {
                    mask.hidden = true;
                }
            });
            mask.querySelectorAll('[data-close-modal]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    mask.hidden = true;
                });
            });
        });
    }

    function initLogout() {
        const btn = document.getElementById('logoutBtn');
        if (!btn) {
            return;
        }
        btn.addEventListener('click', async function () {
            try {
                await request('/api/auth/logout', { method: 'POST' });
            } catch (e) {
                // 即使会话已失效也直接回到登录页
            }
            location.href = '/login';
        });
    }

    function initPage() {
        bindMaskClose();
        initLogout();
    }

    document.addEventListener('DOMContentLoaded', initPage);

    window.App = {
        request: request,
        escapeHtml: escapeHtml,
        formatDateTime: formatDateTime,
        parseDateTime: parseDateTime,
        statusText: statusText,
        statusBadge: statusBadge,
        wrongStatusBadge: wrongStatusBadge,
        roleText: roleText,
        toast: toast,
        openModal: openModal,
        closeModal: closeModal,
        renderPager: renderPager
    };
})();
