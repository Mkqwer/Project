/*
 * 미니게임 공통 : 게임 결과 표시 + 점수 저장 (AJAX)
 * 각 게임 화면의 <body data-login="true / false"> 값으로 로그인 여부를 판단
 * (화면에서 막는 건 편의용이고, 실제 차단은 서버 GameController에서 함)
 */
const GameCommon = {

    // 로그인 상태인지 확인
    isLogin() {
        return document.body.dataset.login === 'true';
    },

    // 게임이 끝났을 때 결과 영역(기록 저장 버튼) 표시
    // gameType : 'number' | 'reaction' | 'tetris',  score : 점수
    showResult(gameType, score) {
        const box = document.getElementById('save-box');
        const btn = document.getElementById('btn-save');
        const msg = document.getElementById('save-msg');

        box.hidden = false;
        msg.textContent = '';
        msg.className = 'save-msg';

        // 비로그인 → 저장 버튼 대신 로그인 안내
        if (!this.isLogin()) {
            btn.hidden = true;
            msg.innerHTML = '로그인하면 기록을 저장하고 랭킹에 올릴 수 있어요. <a href="/member/login">로그인</a>';
            return;
        }

        btn.hidden = false;
        btn.disabled = false;
        btn.textContent = '기록 저장';
        btn.onclick = () => this.save(gameType, score, btn, msg);
    },

    // 새 게임 시작 시 결과 영역 숨기기
    hideResult() {
        const box = document.getElementById('save-box');
        if (box) box.hidden = true;
    },

    // 점수 저장 요청 POST /game/score
    // 응답 : {"success": true, "myBest": 5}  또는  {"success": false, "message": "..."}
    save(gameType, score, btn, msg) {
        btn.disabled = true;               // 중복 저장 방지
        btn.textContent = '저장 중...';

        fetch('/game/score', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ gameType: gameType, score: score })
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                btn.textContent = '저장 완료 ✔';
                msg.textContent = '기록이 저장되었습니다!';
                msg.classList.add('ok');

                // 화면 오른쪽 위 "내 최고 기록" 갱신
                const bestEl = document.getElementById('my-best');
                if (bestEl && data.myBest != null) bestEl.textContent = data.myBest;
            } else {
                btn.disabled = false;
                btn.textContent = '기록 저장';
                msg.textContent = data.message;
                msg.classList.add('err');
            }
        })
        .catch(() => {
            btn.disabled = false;
            btn.textContent = '기록 저장';
            msg.textContent = '서버와 통신할 수 없습니다.';
            msg.classList.add('err');
        });
    }
};
