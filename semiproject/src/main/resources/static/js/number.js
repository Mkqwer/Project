/**
 * 숫자 맞추기 (Up / Down)
 * 1~100 사이의 숫자를 맞히고, 시도 횟수가 점수(낮을수록 좋음)
 */
(() => {
    const MIN = 1, MAX = 100;

    const input   = document.getElementById('guess-input');
    const btn     = document.getElementById('btn-guess');
    const hint    = document.getElementById('hint');
    const countEl = document.getElementById('try-count');
    const history = document.getElementById('history');
    const restart = document.getElementById('btn-restart');

    let answer, tries, finished, low, high;

    function init() {
        answer = Math.floor(Math.random() * MAX) + MIN;
        tries = 0;
        finished = false;
        low = MIN; high = MAX;

        countEl.textContent = '0';
        hint.textContent = `${MIN} ~ ${MAX} 사이의 숫자를 입력하세요`;
        hint.className = 'hint';
        history.innerHTML = '';
        input.value = '';
        input.disabled = false;
        btn.disabled = false;
        restart.hidden = true;
        GameCommon.hideResult();
        input.focus();
    }

    function guess() {
        if (finished) return;

        const value = Number(input.value);
        if (!Number.isInteger(value) || value < MIN || value > MAX) {
            hint.textContent = `${MIN} ~ ${MAX} 사이의 정수를 입력하세요`;
            hint.className = 'hint warn';
            input.select();
            return;
        }

        tries++;
        countEl.textContent = tries;

        const li = document.createElement('li');

        if (value === answer) {
            finished = true;
            hint.textContent = `🎉 정답! ${answer}을(를) ${tries}번 만에 맞췄습니다.`;
            hint.className = 'hint ok';
            li.textContent = `${value} — 정답`;
            li.className = 'ok';
            input.disabled = true;
            btn.disabled = true;
            restart.hidden = false;
            GameCommon.showResult('number', tries);
        } else if (value < answer) {
            low = Math.max(low, value + 1);
            hint.textContent = `UP ⬆  (${low} ~ ${high})`;
            hint.className = 'hint up';
            li.textContent = `${value} — UP`;
        } else {
            high = Math.min(high, value - 1);
            hint.textContent = `DOWN ⬇  (${low} ~ ${high})`;
            hint.className = 'hint down';
            li.textContent = `${value} — DOWN`;
        }

        history.prepend(li);
        input.value = '';
        input.focus();
    }

    btn.addEventListener('click', guess);
    input.addEventListener('keydown', e => { if (e.key === 'Enter') guess(); });
    restart.addEventListener('click', init);

    init();
})();
