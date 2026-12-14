/**
 * 반응속도 테스트
 * 화면이 초록색으로 바뀌면 클릭. 5회 평균(ms)이 점수(낮을수록 좋음)
 * 초록색이 되기 전에 누르면 해당 라운드는 다시 진행
 */
(() => {
    const ROUNDS = 5;

    const pad     = document.getElementById('pad');
    const title   = document.getElementById('pad-title');
    const sub     = document.getElementById('pad-sub');
    const roundEl = document.getElementById('round');
    const list    = document.getElementById('records');

    // state: 'ready'(시작 전) | 'waiting'(빨강, 기다리는 중) | 'go'(초록, 클릭!) | 'between'(라운드 사이) | 'done'
    let state, timer, startTime, records;

    function setPad(cls, t, s) {
        pad.className = 'pad ' + cls;
        title.textContent = t;
        sub.textContent = s;
    }

    function init() {
        clearTimeout(timer);
        state = 'ready';
        records = [];
        list.innerHTML = '';
        roundEl.textContent = `0 / ${ROUNDS}`;
        GameCommon.hideResult();
        setPad('ready', '클릭해서 시작', `초록색으로 바뀌면 최대한 빨리 클릭하세요 (총 ${ROUNDS}회)`);
    }

    function startRound() {
        state = 'waiting';
        setPad('waiting', '기다리세요...', '초록색이 되면 클릭!');
        const delay = 1500 + Math.random() * 2500;   // 1.5초 ~ 4초 랜덤
        timer = setTimeout(() => {
            state = 'go';
            startTime = performance.now();
            setPad('go', '지금 클릭!', '');
        }, delay);
    }

    function addRecord(ms) {
        records.push(ms);
        roundEl.textContent = `${records.length} / ${ROUNDS}`;
        const li = document.createElement('li');
        li.textContent = `${records.length}회차: ${ms} ms`;
        list.appendChild(li);
    }

    function finish() {
        state = 'done';
        const avg = Math.round(records.reduce((a, b) => a + b, 0) / records.length);
        setPad('done', `평균 ${avg} ms`, '클릭하면 다시 시작합니다');
        GameCommon.showResult('reaction', avg);
    }

    pad.addEventListener('mousedown', () => {
        switch (state) {
            case 'ready':
            case 'between':
                startRound();
                break;

            case 'waiting':                       // 너무 빨리 누름
                clearTimeout(timer);
                state = 'between';
                setPad('early', '너무 빨라요! 😅', '이번 회차는 무효 — 클릭해서 다시 시도');
                break;

            case 'go': {
                const ms = Math.round(performance.now() - startTime);
                addRecord(ms);
                if (records.length >= ROUNDS) {
                    finish();
                } else {
                    state = 'between';
                    setPad('result', `${ms} ms`, '클릭해서 다음 회차');
                }
                break;
            }

            case 'done':
                init();
                break;
        }
    });

    init();
})();
