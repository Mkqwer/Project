/**
 * 테트리스
 * 조작: ← → 이동(꾹 누르면 연속 이동), ↑ 회전, ↓ 내리기(꾹 누르면 계속), Space 바로 떨어뜨리기,
 *       왼쪽 Shift 홀드(저장/꺼내기, 블록 1개당 1번만), P 일시정지
 * 점수(높을수록 좋음): 한 번에 지운 줄 수에 따라 100 / 300 / 500 / 800 × 레벨
 * 10줄 지울 때마다 레벨 +1 → 떨어지는 속도가 빨라짐
 */
(() => {
    const COLS = 10, ROWS = 20, SIZE = 30;          // 칸 수, 한 칸 픽셀
    const LINE_SCORE = [0, 100, 300, 500, 800];

    // ---------- 꾹 누르기 설정 (ms) ----------
    const DAS  = 150;   // 꾹 눌렀을 때 연속 이동이 시작되기까지 시간 (작을수록 빨리 시작)
    const ARR  = 40;    // 연속 이동 간격 (작을수록 빠름)
    const SOFT = 40;    // ↓ 꾹 누를 때 내려가는 간격

    const canvas  = document.getElementById('board');
    const ctx     = canvas.getContext('2d');
    const nextCv  = document.getElementById('next');
    const nctx    = nextCv.getContext('2d');
    const holdCv  = document.getElementById('hold');
    const hctx    = holdCv ? holdCv.getContext('2d') : null;
    const scoreEl = document.getElementById('score');
    const linesEl = document.getElementById('lines');
    const levelEl = document.getElementById('level');
    const overlay = document.getElementById('overlay');
    const ovTitle = document.getElementById('overlay-title');
    const ovSub   = document.getElementById('overlay-sub');
    const btnStart = document.getElementById('btn-start');

    if (!hctx) console.warn('[tetris] id="hold" 캔버스를 찾을 수 없습니다. tetris.html을 확인하세요.');

    canvas.width = COLS * SIZE;
    canvas.height = ROWS * SIZE;

    // 7가지 블록 (숫자 = 색 번호)
    const SHAPES = {
        I: [[0,0,0,0],[1,1,1,1],[0,0,0,0],[0,0,0,0]],
        O: [[2,2],[2,2]],
        T: [[0,3,0],[3,3,3],[0,0,0]],
        S: [[0,4,4],[4,4,0],[0,0,0]],
        Z: [[5,5,0],[0,5,5],[0,0,0]],
        J: [[6,0,0],[6,6,6],[0,0,0]],
        L: [[0,0,7],[7,7,7],[0,0,0]]
    };
    const COLORS = [null, '#22c3e6', '#f5c518', '#a259e6', '#4cc764', '#ec4a4a', '#3d6fe0', '#f28c28'];

    let board, piece, next, bag, hold = null;
    // 홀드 사용 가능 여부 : 홀드하면 false → 블록이 바닥에 고정되면 다시 true
    // (블록 1개당 홀드 1번만 → Shift 연타로 블록을 계속 바꾸는 것 방지)
    let canHold = true;
    let score, lines, level;
    let dropInterval, dropCounter, lastTime;
    let running = false, paused = false, gameOver = false, rafId = null;

    // 꾹 누르기 상태
    const held = { left: false, right: false, down: false };
    let moveDir = 0, moveTimer = 0, dasDone = false, softTimer = 0;

    // ---------- 블록 생성 ----------
    function makePiece(type) {
        return { type, matrix: SHAPES[type].map(r => [...r]), x: 0, y: 0 };
    }

    // 7개를 섞어 한 묶음씩 꺼냄 → 같은 블록만 계속 나오는 것 방지
    function nextFromBag() {
        if (!bag || bag.length === 0) {
            bag = Object.keys(SHAPES);
            for (let i = bag.length - 1; i > 0; i--) {
                const j = Math.floor(Math.random() * (i + 1));
                [bag[i], bag[j]] = [bag[j], bag[i]];
            }
        }
        return makePiece(bag.pop());
    }

    // 현재 블록을 맨 위 가운데에 놓기 (놓자마자 겹치면 게임 오버)
    function placePiece() {
        piece.x = Math.floor((COLS - piece.matrix[0].length) / 2);
        piece.y = piece.matrix[0].every(v => v === 0) ? -1 : 0;   // I블록은 첫 줄이 비어 있음
        if (collide(piece.matrix, piece.x, piece.y)) {
            endGame();
        }
    }

    function spawn() {
        piece = next || nextFromBag();
        next = nextFromBag();
        placePiece();
        drawNext();
    }

    // ---------- 충돌 검사 ----------
    function collide(matrix, ox, oy) {
        for (let y = 0; y < matrix.length; y++) {
            for (let x = 0; x < matrix[y].length; x++) {
                if (!matrix[y][x]) continue;
                const bx = ox + x, by = oy + y;
                if (bx < 0 || bx >= COLS || by >= ROWS) return true;
                if (by >= 0 && board[by][bx]) return true;
            }
        }
        return false;
    }

    // ---------- 회전 (시계 방향) + 벽에 붙어 있을 때 옆으로 밀어서 회전 ----------
    function rotate(matrix) {
        const n = matrix.length;
        const res = Array.from({ length: n }, () => Array(n).fill(0));
        for (let y = 0; y < n; y++)
            for (let x = 0; x < n; x++)
                res[x][n - 1 - y] = matrix[y][x];
        return res;
    }

    function tryRotate() {
        const rotated = rotate(piece.matrix);
        for (const kick of [0, -1, 1, -2, 2]) {
            if (!collide(rotated, piece.x + kick, piece.y)) {
                piece.matrix = rotated;
                piece.x += kick;
                return;
            }
        }
    }

    // ---------- 이동 ----------
    function move(dx) {
        if (!collide(piece.matrix, piece.x + dx, piece.y)) piece.x += dx;
    }

    function softDrop() {
        if (!collide(piece.matrix, piece.x, piece.y + 1)) {
            piece.y++;
            score += 1;                 // 직접 내리면 1점
        } else {
            lockPiece();
        }
        dropCounter = 0;
        updateHud();
    }

    function hardDrop() {
        let dist = 0;
        while (!collide(piece.matrix, piece.x, piece.y + 1)) {
            piece.y++;
            dist++;
        }
        score += dist * 2;              // 바로 떨어뜨리면 칸당 2점
        lockPiece();
        dropCounter = 0;
        updateHud();
    }

    // ---------- 꾹 누르기 처리 ----------
    function resetKeys() {
        held.left = held.right = held.down = false;
        moveDir = 0; moveTimer = 0; dasDone = false; softTimer = 0;
    }

    // 좌우 방향 누르기 시작
    function startMove(dir) {
        moveDir = dir;
        moveTimer = 0;
        dasDone = false;
        move(dir);                      // 누르는 즉시 1칸
    }

    // 매 프레임마다 꾹 누른 키 처리
    function handleHeldKeys(delta) {
        delta = Math.min(delta, 100);   // 탭 전환 후 돌아왔을 때 한꺼번에 튀는 것 방지

        if (moveDir !== 0) {
            moveTimer += delta;
            if (!dasDone) {
                if (moveTimer >= DAS) {
                    dasDone = true;
                    moveTimer = 0;
                    move(moveDir);
                }
            } else {
                while (moveTimer >= ARR) {
                    moveTimer -= ARR;
                    move(moveDir);
                }
            }
        }

        if (held.down) {
            softTimer += delta;
            while (softTimer >= SOFT && running) {
                softTimer -= SOFT;
                softDrop();
            }
        }
    }

    // ---------- 홀드(저장) : 현재 블록 ↔ 저장된 블록 교체 (블록 1개당 1번만) ----------
    function doHold() {
        if (!canHold) return;           // 이미 홀드했으면 블록을 놓을 때까지 아무 일도 안 함
        canHold = false;                // 이번 블록은 홀드 사용 완료

        const curType = piece.type;
        if (hold) {
            piece = makePiece(hold);    // 저장해 둔 블록 꺼내기
            placePiece();
        } else {
            spawn();                    // 처음 저장이면 다음 블록으로 진행
        }
        hold = curType;
        dropCounter = 0;
        drawHold();
    }

    // ---------- 블록 고정 + 줄 지우기 ----------
    function lockPiece() {
        piece.matrix.forEach((row, y) => row.forEach((v, x) => {
            if (v && piece.y + y >= 0) board[piece.y + y][piece.x + x] = v;
        }));
        // 화면 위로 삐져나온 채로 고정되면 게임 오버
        if (piece.matrix.some((row, y) => row.some(v => v) && piece.y + y < 0)) {
            endGame();
            return;
        }
        clearLines();
        canHold = true;                 // 블록을 놓았으니 다음 블록은 다시 홀드 가능
        spawn();
        drawHold();                     // 흐리게 보이던 HOLD 칸을 다시 진하게
    }

    function clearLines() {
        let cleared = 0;
        for (let y = ROWS - 1; y >= 0; y--) {
            if (board[y].every(v => v)) {
                board.splice(y, 1);
                board.unshift(Array(COLS).fill(0));
                cleared++;
                y++;                    // 한 줄 당겨졌으니 같은 줄 다시 검사
            }
        }
        if (cleared > 0) {
            score += LINE_SCORE[cleared] * level;
            lines += cleared;
            const newLevel = Math.floor(lines / 10) + 1;
            if (newLevel !== level) {
                level = newLevel;
                dropInterval = Math.max(100, 1000 - (level - 1) * 90);
            }
        }
    }

    // ---------- 그리기 ----------
    function drawCell(c, x, y, colorIdx, size, alpha = 1) {
        c.globalAlpha = alpha;
        c.fillStyle = COLORS[colorIdx];
        c.fillRect(x * size + 1, y * size + 1, size - 2, size - 2);
        c.globalAlpha = 1;
    }

    function ghostY() {
        let gy = piece.y;
        while (!collide(piece.matrix, piece.x, gy + 1)) gy++;
        return gy;
    }

    function draw() {
        ctx.fillStyle = '#111418';
        ctx.fillRect(0, 0, canvas.width, canvas.height);

        // 격자
        ctx.strokeStyle = '#1e232a';
        for (let x = 1; x < COLS; x++) { ctx.beginPath(); ctx.moveTo(x * SIZE, 0); ctx.lineTo(x * SIZE, canvas.height); ctx.stroke(); }
        for (let y = 1; y < ROWS; y++) { ctx.beginPath(); ctx.moveTo(0, y * SIZE); ctx.lineTo(canvas.width, y * SIZE); ctx.stroke(); }

        // 쌓인 블록
        board.forEach((row, y) => row.forEach((v, x) => { if (v) drawCell(ctx, x, y, v, SIZE); }));

        if (!piece || gameOver) return;

        // 떨어질 위치 미리보기(고스트)
        const gy = ghostY();
        piece.matrix.forEach((row, y) => row.forEach((v, x) => {
            if (v && gy + y >= 0) drawCell(ctx, piece.x + x, gy + y, v, SIZE, 0.2);
        }));

        // 현재 블록
        piece.matrix.forEach((row, y) => row.forEach((v, x) => {
            if (v && piece.y + y >= 0) drawCell(ctx, piece.x + x, piece.y + y, v, SIZE);
        }));
    }

    // NEXT / HOLD 작은 화면 공용
    // alpha : 1이면 진하게, 0.3이면 흐리게 (홀드를 못 쓰는 상태 표시용)
    function drawPreview(c, cv, p, alpha = 1) {
        const s = 24;
        c.fillStyle = '#111418';
        c.fillRect(0, 0, cv.width, cv.height);
        if (!p) return;
        const m = p.matrix;
        const offX = (cv.width / s - m[0].length) / 2;
        const offY = (cv.height / s - m.length) / 2;
        m.forEach((row, y) => row.forEach((v, x) => { if (v) drawCell(c, x + offX, y + offY, v, s, alpha); }));
    }

    function drawNext() {
        drawPreview(nctx, nextCv, next);
    }

    function drawHold() {
        if (!hctx) return;
        // 홀드를 이미 쓴 상태면 저장된 블록을 흐리게 그려서 "지금은 못 씀"을 표시
        drawPreview(hctx, holdCv, hold ? makePiece(hold) : null, canHold ? 1 : 0.3);
    }

    function updateHud() {
        scoreEl.textContent = score.toLocaleString();
        linesEl.textContent = lines;
        levelEl.textContent = level;
    }

    function showOverlay(t, s, btnText) {
        ovTitle.textContent = t;
        ovSub.textContent = s;
        btnStart.textContent = btnText;
        btnStart.hidden = !btnText;
        overlay.hidden = false;
    }

    // ---------- 게임 루프 ----------
    function loop(time = 0) {
        if (!running) return;
        const delta = time - lastTime;
        lastTime = time;

        if (!paused) {
            handleHeldKeys(delta);      // 꾹 누른 키 먼저 처리
            if (!running) return;       // ↓ 누르다 게임 오버된 경우

            dropCounter += delta;
            if (dropCounter > dropInterval) {
                if (!collide(piece.matrix, piece.x, piece.y + 1)) {
                    piece.y++;
                } else {
                    lockPiece();
                }
                dropCounter = 0;
                updateHud();
            }
            draw();
        }
        if (running) rafId = requestAnimationFrame(loop);
    }

    function start() {
        board = Array.from({ length: ROWS }, () => Array(COLS).fill(0));
        score = 0; lines = 0; level = 1;
        dropInterval = 1000; dropCounter = 0;
        bag = []; next = null; hold = null; canHold = true;
        gameOver = false; paused = false; running = true;
        resetKeys();

        overlay.hidden = true;
        GameCommon.hideResult();
        spawn();
        drawHold();
        updateHud();
        lastTime = performance.now();
        cancelAnimationFrame(rafId);
        rafId = requestAnimationFrame(loop);
    }

    function endGame() {
        running = false;
        gameOver = true;
        resetKeys();
        cancelAnimationFrame(rafId);
        draw();
        showOverlay('GAME OVER', `점수 ${score.toLocaleString()}점 · ${lines}줄`, '다시 하기');
        GameCommon.showResult('tetris', score);
    }

    function togglePause() {
        if (!running) return;
        paused = !paused;
        resetKeys();
        if (paused) {
            showOverlay('일시정지', 'P 키를 누르면 계속합니다', '');
        } else {
            overlay.hidden = true;
            lastTime = performance.now();
        }
    }

    // ---------- 키보드 ----------
    document.addEventListener('keydown', e => {
        const keys = ['ArrowLeft', 'ArrowRight', 'ArrowDown', 'ArrowUp', ' '];
        if (running && keys.includes(e.key)) e.preventDefault();   // 화면 스크롤 방지

        if (e.key === 'p' || e.key === 'P' || e.key === 'ㅔ') { togglePause(); return; }
        if (!running || paused) return;
        if (e.repeat) return;           // 키보드 자체 반복 입력은 무시 (게임이 직접 처리)

        if (e.code === 'ShiftLeft') {
            doHold();
        } else {
            switch (e.key) {
                case 'ArrowLeft':
                    held.left = true;
                    startMove(-1);
                    break;
                case 'ArrowRight':
                    held.right = true;
                    startMove(1);
                    break;
                case 'ArrowDown':
                    held.down = true;
                    softTimer = 0;
                    softDrop();
                    break;
                case 'ArrowUp':
                    tryRotate();
                    break;
                case ' ':
                    hardDrop();
                    break;
            }
        }
        if (running) draw();
    });

    document.addEventListener('keyup', e => {
        switch (e.key) {
            case 'ArrowLeft':
                held.left = false;
                // 왼쪽을 뗐는데 오른쪽을 아직 누르고 있으면 오른쪽으로 전환
                if (moveDir === -1) held.right ? startMove(1) : (moveDir = 0);
                break;
            case 'ArrowRight':
                held.right = false;
                if (moveDir === 1) held.left ? startMove(-1) : (moveDir = 0);
                break;
            case 'ArrowDown':
                held.down = false;
                break;
        }
    });

    // 다른 창으로 전환하면 키가 눌린 채로 남지 않게
    window.addEventListener('blur', resetKeys);

    btnStart.addEventListener('click', start);

    // 첫 화면
    board = Array.from({ length: ROWS }, () => Array(COLS).fill(0));
    draw();
    drawHold();
    showOverlay('TETRIS', '← → 이동 · ↑ 회전 · ↓ 내리기 · Space 바로 내리기 · 왼쪽 Shift 홀드 · P 일시정지', '게임 시작');
})();