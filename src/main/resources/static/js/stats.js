(function () {
    const role = document.body.dataset.role;
    const canFilterUser = role !== 'STUDENT';
    const filterForm = document.getElementById('statsFilter');
    const userIdInput = document.getElementById('userId');
    const resetBtn = document.getElementById('statsResetBtn');
    const knowledgeTbody = document.getElementById('knowledgeTbody');

    const accuracyEl = document.getElementById('accuracyChart');
    const accuracyEmpty = document.getElementById('accuracyEmpty');
    const statusEl = document.getElementById('statusChart');
    const statusEmpty = document.getElementById('statusEmpty');

    let accuracyChart = null;
    let statusChart = null;
    let currentUserId = '';

    init();

    function init() {
        bindEvents();
        window.addEventListener('resize', function () {
            if (accuracyChart) {
                accuracyChart.resize();
            }
            if (statusChart) {
                statusChart.resize();
            }
        });
        loadStats();
    }

    function bindEvents() {
        if (filterForm) {
            filterForm.addEventListener('submit', function (event) {
                event.preventDefault();
                const value = userIdInput.value.trim();
                if (value && (!/^\d+$/.test(value) || Number(value) < 1)) {
                    App.toast('学员 ID 必须为正整数', 'error');
                    return;
                }
                currentUserId = value;
                loadStats();
            });
        }
        if (resetBtn) {
            resetBtn.addEventListener('click', function () {
                if (userIdInput) {
                    userIdInput.value = '';
                }
                currentUserId = '';
                loadStats();
            });
        }
    }

    async function loadStats() {
        const url = '/api/stats/overview' + (canFilterUser && currentUserId ? '?userId=' + encodeURIComponent(currentUserId) : '');
        try {
            const data = await App.request(url);
            render(data || {});
        } catch (err) {
            App.toast(err.message, 'error');
        }
    }

    function setText(id, value) {
        const el = document.getElementById(id);
        if (el) {
            el.textContent = value;
        }
    }

    function percent(value) {
        return Number(value || 0).toFixed(2) + '%';
    }

    function render(data) {
        setText('statTotalPractices', data.totalPractices == null ? 0 : data.totalPractices);
        setText('statGradedCount', data.gradedCount == null ? 0 : data.gradedCount);
        setText('statDoingCount', data.doingCount == null ? 0 : data.doingCount);
        setText('statAccuracyRate', percent(data.accuracyRate));
        setText('statTotalQuestions', data.totalQuestions == null ? 0 : data.totalQuestions);
        setText('statTotalCorrect', data.totalCorrect == null ? 0 : data.totalCorrect);

        const stats = data.knowledgeStats || [];
        renderKnowledgeTable(stats);
        renderAccuracyChart(stats);
        renderStatusChart(data);
    }

    function renderKnowledgeTable(stats) {
        if (!stats.length) {
            knowledgeTbody.innerHTML = '<tr><td colspan="5" class="empty-cell">暂无知识点统计数据</td></tr>';
            return;
        }
        knowledgeTbody.innerHTML = stats.map(function (item) {
            return '<tr>' +
                '<td><span class="badge badge-blue">' + App.escapeHtml(item.knowledgeTag) + '</span></td>' +
                '<td>' + (item.practiceCount == null ? 0 : item.practiceCount) + '</td>' +
                '<td>' + (item.totalQuestions == null ? 0 : item.totalQuestions) + '</td>' +
                '<td>' + (item.totalCorrect == null ? 0 : item.totalCorrect) + '</td>' +
                '<td>' + percent(item.accuracyRate) + '</td>' +
                '</tr>';
        }).join('');
    }

    function disposeChart(which) {
        if (which === 'accuracy' && accuracyChart) {
            accuracyChart.dispose();
            accuracyChart = null;
        }
        if (which === 'status' && statusChart) {
            statusChart.dispose();
            statusChart = null;
        }
    }

    function renderAccuracyChart(stats) {
        if (!stats.length) {
            disposeChart('accuracy');
            accuracyEl.hidden = true;
            accuracyEmpty.hidden = false;
            return;
        }
        accuracyEl.hidden = false;
        accuracyEmpty.hidden = true;
        if (!accuracyChart) {
            accuracyChart = echarts.init(accuracyEl);
        }
        accuracyChart.setOption({
            tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
            grid: { left: 52, right: 24, top: 32, bottom: 42 },
            xAxis: {
                type: 'category',
                data: stats.map(function (item) {
                    return item.knowledgeTag;
                }),
                axisLabel: { interval: 0, rotate: stats.length > 5 ? 20 : 0 }
            },
            yAxis: {
                type: 'value',
                min: 0,
                max: 100,
                axisLabel: { formatter: '{value}%' }
            },
            series: [{
                name: '正确率',
                type: 'bar',
                barMaxWidth: 44,
                data: stats.map(function (item) {
                    return Number(item.accuracyRate || 0);
                }),
                itemStyle: { color: '#2563eb', borderRadius: [4, 4, 0, 0] },
                label: {
                    show: true,
                    position: 'top',
                    formatter: function (params) {
                        return params.value + '%';
                    }
                }
            }]
        }, true);
    }

    function renderStatusChart(data) {
        const graded = Number(data.gradedCount || 0);
        const doing = Number(data.doingCount || 0);
        const other = Math.max(Number(data.totalPractices || 0) - graded - doing, 0);
        const pieData = [];
        if (graded > 0) {
            pieData.push({ name: '已批改', value: graded });
        }
        if (doing > 0) {
            pieData.push({ name: '答题中', value: doing });
        }
        if (other > 0) {
            pieData.push({ name: '其他', value: other });
        }
        if (!pieData.length) {
            disposeChart('status');
            statusEl.hidden = true;
            statusEmpty.hidden = false;
            return;
        }
        statusEl.hidden = false;
        statusEmpty.hidden = true;
        if (!statusChart) {
            statusChart = echarts.init(statusEl);
        }
        statusChart.setOption({
            color: ['#16a34a', '#2563eb', '#f59e0b', '#9ca3af'],
            tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
            legend: { bottom: 0 },
            series: [{
                name: '练习状态',
                type: 'pie',
                radius: ['38%', '60%'],
                center: ['50%', '45%'],
                avoidLabelOverlap: true,
                label: { formatter: '{b}\n{c} 单', fontSize: 12, lineHeight: 16 },
                labelLine: { length: 10, length2: 8 },
                data: pieData
            }]
        }, true);
    }
})();
