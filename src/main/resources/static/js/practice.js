(function () {
    const currentUserId = Number(document.body.dataset.userId);
    const practiceId = document.body.dataset.practiceId;

    const pageTitle = document.getElementById('practiceTitle');
    const pageNo = document.getElementById('practiceNo');
    const errorCard = document.getElementById('errorCard');
    const errorText = document.getElementById('errorText');
    const detailRoot = document.getElementById('detailRoot');
    const summaryCard = document.getElementById('summaryCard');
    const itemsWrap = document.getElementById('itemsWrap');

    const OPTION_KEYS = ['A', 'B', 'C', 'D'];

    let detail = null;
    let timerId = null;
    let timeoutHandled = false;

    init();

    function init() {
        summaryCard.addEventListener('click', onClick);
        loadDetail();
    }

    async function loadDetail() {
        try {
            const data = await App.request('/api/practices/' + practiceId);
            detail = data;
            const deadline = App.parseDateTime(data.deadline);
            timeoutHandled = data.status === 'DOING' && deadline !== null && deadline.getTime() <= Date.now();
            errorCard.hidden = true;
            detailRoot.hidden = false;
            render();
        } catch (err) {
            clearTimer();
            detail = null;
            detailRoot.hidden = true;
            errorCard.hidden = false;
            errorText.textContent = err.message;
            pageTitle.textContent = '练习详情';
            pageNo.textContent = '无法加载该练习单';
        }
    }

    function clearTimer() {
        if (timerId) {
            clearInterval(timerId);
            timerId = null;
        }
    }

    function escape(value) {
        return App.escapeHtml(value);
    }

    function render() {
        clearTimer();
        const d = detail;
        const isOwner = d.userId === currentUserId;
        const isGraded = d.status === 'GRADED';
        const deadline = App.parseDateTime(d.deadline);
        const overdue = deadline !== null && deadline.getTime() <= Date.now();

        pageTitle.textContent = d.title || '练习详情';
        pageNo.textContent = '练习单号：' + d.practiceNo;

        let actionHtml = '';
        let startTimer = false;
        if (d.status === 'NOT_STARTED') {
            actionHtml = isOwner
                ? '<button type="button" class="btn btn-primary" data-action="start">开始答题</button>'
                : '<span class="text-muted">该练习尚未开始答题，仅创建者可开始。</span>';
        } else if (d.status === 'DOING') {
            if (isOwner) {
                if (overdue) {
                    actionHtml = '<span class="countdown urgent">已超时</span>' +
                        '<button type="button" class="btn btn-light" data-action="refresh">刷新</button>' +
                        '<button type="button" class="btn btn-primary" disabled>交卷</button>';
                } else {
                    actionHtml = '<span>剩余时间：<span class="countdown" id="countdown">--:--</span></span>' +
                        '<button type="button" class="btn btn-light" data-action="refresh">刷新</button>' +
                        '<button type="button" class="btn btn-primary" id="submitBtn" data-action="submit">交卷</button>';
                    startTimer = true;
                }
            } else {
                actionHtml = '<span class="text-muted">学员正在答题中，仅本人可作答与交卷。</span>' +
                    '<button type="button" class="btn btn-light" data-action="refresh">刷新</button>';
            }
        } else if (d.status === 'SUBMITTED') {
            actionHtml = '<span class="text-muted">练习已提交，等待系统批改。</span>' +
                '<button type="button" class="btn btn-light" data-action="refresh">刷新</button>';
        } else if (d.status === 'EXPIRED') {
            actionHtml = '<span class="text-muted">练习已过期，无法继续作答。</span>';
        } else if (d.status === 'GRADED') {
            actionHtml = '<span class="badge badge-green">得分 ' + d.userScore + ' / ' + d.totalScore + '</span>' +
                '<span class="badge badge-blue">答对 ' + d.correctCount + ' / ' + d.totalCount + ' 题</span>';
        }

        const meta = [
            ['状态', App.statusBadge(d.status)],
            ['知识点', escape(d.knowledgeTag || '-')],
            ['题目数', (d.totalCount == null ? '-' : d.totalCount) + ' 题'],
            ['总分', (d.totalScore == null ? '-' : d.totalScore) + ' 分'],
            ['限时', (d.durationMinutes == null ? '-' : d.durationMinutes) + ' 分钟'],
            ['创建时间', App.formatDateTime(d.createTime)],
            ['开始时间', App.formatDateTime(d.startTime)],
            ['截止时间', App.formatDateTime(d.deadline)],
            ['提交时间', App.formatDateTime(d.submitTime)]
        ];
        if (isGraded) {
            meta.push(['我的得分', d.userScore + ' / ' + d.totalScore + ' 分']);
        }

        summaryCard.innerHTML =
            '<div class="page-head" style="margin-bottom:12px">' +
            '<div><h2 style="font-size:17px">' + escape(d.title) + '</h2>' +
            '<div class="text-muted" style="font-size:13px">' + escape(d.practiceNo) + '</div></div>' +
            '<div class="toolbar" style="margin-bottom:0">' + actionHtml + '</div>' +
            '</div>' +
            '<div class="detail-grid">' + meta.map(function (item) {
                return '<div><div class="label">' + item[0] + '</div><div>' + item[1] + '</div></div>';
            }).join('') + '</div>';

        renderItems();

        if (startTimer) {
            startCountdown();
        }
    }

    function renderItems() {
        const d = detail;
        const isOwner = d.userId === currentUserId;
        const isGraded = d.status === 'GRADED';
        const editable = isOwner && d.status === 'DOING';
        const items = d.items || [];

        if (!items.length) {
            itemsWrap.innerHTML = '<div class="card text-muted">该练习单暂无题目明细</div>';
            return;
        }

        itemsWrap.innerHTML = items.map(function (item, index) {
            const options = item.options || {};
            const optionsHtml = OPTION_KEYS.map(function (key) {
                let cls = 'option-item';
                let control = '';
                if (editable) {
                    const checked = item.userAnswer === key ? ' checked' : '';
                    control = '<input type="radio" name="item-' + item.id + '" value="' + key + '"' + checked + '>';
                    cls += ' editable';
                } else if (isGraded) {
                    cls += ' readonly';
                    if (key === item.correctAnswer) {
                        cls += ' correct';
                    } else if (key === item.userAnswer) {
                        cls += ' wrong';
                    }
                } else {
                    cls += ' readonly';
                }
                return '<label class="' + cls + '">' + control +
                    '<span class="option-key">' + key + '.</span>' +
                    '<span>' + escape(options[key] || '') + '</span></label>';
            }).join('');

            let resultHtml = '';
            if (isGraded) {
                const correct = item.isCorrect === 1;
                resultHtml = '<div class="answer-line">' +
                    '我的答案：<span class="' + (correct ? 'right' : 'wrong') + '">' + escape(item.userAnswer || '未作答') + '</span>' +
                    '　正确答案：<span class="right">' + escape(item.correctAnswer || '-') + '</span>' +
                    '　' + (correct
                        ? '<span class="badge badge-green">答对 +' + (item.score == null ? 0 : item.score) + ' 分</span>'
                        : '<span class="badge badge-red">答错 0 分</span>') +
                    '</div>' +
                    '<div class="analysis-box"><strong>解析：</strong>' + escape(item.analysis || '暂无解析') + '</div>';
            }

            return '<div class="question-card">' +
                '<div class="question-head">' +
                '<div class="question-title">' + (index + 1) + '. ' + escape(item.title) + '</div>' +
                '<div class="question-meta">' + (item.score == null ? 0 : item.score) + ' 分</div>' +
                '</div>' +
                '<div class="option-list">' + optionsHtml + '</div>' +
                resultHtml +
                '</div>';
        }).join('');
    }

    function startCountdown() {
        clearTimer();
        const countdownEl = document.getElementById('countdown');
        if (!countdownEl) {
            return;
        }
        const deadline = App.parseDateTime(detail.deadline);
        if (!deadline) {
            countdownEl.textContent = '--:--';
            return;
        }
        const submitBtn = document.getElementById('submitBtn');

        function tick() {
            const remaining = deadline.getTime() - Date.now();
            if (remaining <= 0) {
                countdownEl.textContent = '00:00';
                countdownEl.classList.add('urgent');
                clearTimer();
                if (!timeoutHandled) {
                    timeoutHandled = true;
                    if (submitBtn) {
                        submitBtn.disabled = true;
                    }
                    App.toast('答题时间已到，练习已过期', 'error');
                    setTimeout(loadDetail, 1500);
                }
                return;
            }
            const totalSeconds = Math.floor(remaining / 1000);
            const minutes = Math.floor(totalSeconds / 60);
            const seconds = totalSeconds % 60;
            countdownEl.textContent = String(minutes).padStart(2, '0') + ':' + String(seconds).padStart(2, '0');
            if (remaining <= 60000) {
                countdownEl.classList.add('urgent');
            }
        }

        tick();
        timerId = setInterval(tick, 1000);
    }

    async function onClick(event) {
        const btn = event.target.closest('button[data-action]');
        if (!btn) {
            return;
        }
        const action = btn.getAttribute('data-action');
        if (action === 'start') {
            await startPractice(btn);
        } else if (action === 'submit') {
            await submitPractice(btn);
        } else if (action === 'refresh') {
            await loadDetail();
        }
    }

    async function startPractice(btn) {
        btn.disabled = true;
        btn.textContent = '开始中...';
        try {
            const data = await App.request('/api/practices/' + practiceId + '/start', { method: 'POST' });
            detail = data;
            timeoutHandled = false;
            App.toast('已开始答题，请在规定时间内完成', 'success');
            render();
        } catch (err) {
            App.toast(err.message, 'error');
            await loadDetail();
        }
    }

    async function submitPractice(btn) {
        const items = detail.items || [];
        const answers = {};
        let unanswered = 0;
        items.forEach(function (item) {
            const checked = document.querySelector('input[name="item-' + item.id + '"]:checked');
            if (checked) {
                answers[String(item.id)] = checked.value;
            } else {
                unanswered++;
            }
        });
        const message = unanswered > 0
            ? '还有 ' + unanswered + ' 题未作答，确认交卷吗？交卷后不能修改答案。'
            : '确认交卷吗？交卷后不能修改答案。';
        if (!window.confirm(message)) {
            return;
        }
        btn.disabled = true;
        btn.textContent = '交卷中...';
        try {
            const data = await App.request('/api/practices/' + practiceId + '/submit', {
                method: 'POST',
                body: { answers: answers }
            });
            detail = data;
            clearTimer();
            App.toast('交卷成功，已自动批改', 'success');
            render();
            window.scrollTo({ top: 0, behavior: 'smooth' });
        } catch (err) {
            App.toast(err.message, 'error');
            await loadDetail();
        }
    }
})();
