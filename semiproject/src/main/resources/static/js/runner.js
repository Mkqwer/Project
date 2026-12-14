/**
 * 점프 러너
 * 새싹 캐릭터 "새싹이"가 계속 달리고, 다가오는 장애물을 피하는 게임
 * 조작 : Space / ↑ / W  점프 (길게 누르면 더 높이)
 *        ↓ / S          숙이기
 *        P              일시정지
 *        휴대폰          화면 터치 = 점프, 아래 [숙이기] 버튼
 * 점수(높을수록 좋음) : 달린 거리(m). 시간이 지날수록 속도가 계속 빨라짐 (최고 속도 제한 없음)
 * 난이도 : 거리에 따라 새 장애물이 하나씩 추가되고, 장애물 간격이 점점 좁아짐
 *   0m~    상자 (작은 / 높은 / 넓은)
 *   300m~  드론 편대 (세로로 4대 → 점프로는 못 넘고 숙여야만 통과)
 *   800m~  상자 무더기 (상자 2개 연속, 3칸 넓은 상자 → 길게 점프)
 *   1500m~ 드론 행렬 (편대가 가로로 2~3줄 → 오래 숙이기)
 *   3000m  간격이 가장 좁아짐 (최고 난이도 : 점프 후 착지하자마자 다음 장애물)
 * ※ 장애물 간격은 점프 물리(중력·점프 속도)로 계산한 "통과 가능한 최소 거리"보다
 *   항상 0.1초 이상 여유를 두고 만듦 → 아무리 빨라져도 절대 못 피하는 배치는 나오지 않음
 */
(() => {
    // =========================================================
    // 1. 기본 설정
    // =========================================================
    const W = 900, H = 260;          // 게임 화면 크기 (논리 픽셀, CSS로 폭에 맞춰 늘어남)
    const GROUND = 220;              // 땅의 y 위치 (위에서부터)

    const GRAVITY   = 2600;          // 중력 (px/s²)
    const JUMP_V    = 820;           // 점프 순간 위로 솟는 속도 (px/s)
    const JUMP_CUT  = 320;           // 점프 키를 일찍 떼면 위로 가는 속도를 여기까지 줄임 → 낮은 점프
    const START_SPEED = 360;         // 처음 달리기 속도 (px/s)
    const ACCEL       = 8;           // 1초마다 빨라지는 양 (최고 속도 제한 없이 계속 빨라짐)
    const MAX_STEP    = 20;          // 한 번 계산할 때 장애물이 움직이는 최대 거리(px)
                                     //  → 아주 빨라져도 장애물이 플레이어를 뚫고 지나가지 않게 잘게 나눠 계산
    const SPEED_STEP  = 60;          // 60px/s 빨라질 때마다 속도 단계 +1
    const PX_PER_M    = 40;          // 40px 달리면 1m

    // 거리별 등장 장애물 (m)
    const STACK_FROM  = 300;         // 드론 편대
    const PILE_FROM   = 800;         // 상자 무더기
    const CONVOY_FROM = 1500;        // 드론 행렬
    const HARDEST_AT  = 3000;        // 이 거리에서 장애물 간격이 가장 좁아짐

    // 드론 편대 : 4대를 세로로 쌓음 → 맨 위가 땅에서 30 + 28×4 = 142px
    //  점프 최고 높이는 약 129px(820² ÷ 2 ÷ 2600)라서 어떤 타이밍에 뛰어도 걸림 → 숙이기 강제
    const DRONE_W = 42, DRONE_H = 22, DRONE_GAP = 6, STACK_COUNT = 4;

    // 장애물 간격 공식 (단위 px, speed = 현재 속도 px/s)
    //  아래 숫자는 이 게임의 점프 물리를 그대로 시뮬레이션해서 구한 값
    //  (상자를 넘고 → 착지 → 0.1초 이상 여유를 두고 다음 상자 점프 / 드론 숙이기가 되는 최소 거리)
    //   속도 360 → 약 240px,  1150 → 약 810px,  2000 → 약 1420px,  4000 → 약 2890px
    //  → 이보다 좁으면 착지 전에 다음 장애물에 부딪힘 (점프 물리상 한계)
    //  속도 제한이 없으므로 아주 빠를 때도 필요 거리보다 커지도록 0.73배로 잡음
    const crateGap = () => speed * 0.73 + 20;   // 상자 뒤 최소 간격 (필요 거리 + 약간 여유)
    const duckGap  = () => speed * 0.25 + 80;   // 드론 밑을 숙여 지나간 뒤 일어나서 점프할 거리

    // =========================================================
    // 2. 화면 요소 찾기
    // =========================================================
    const canvas   = document.getElementById('runner');
    const ctx      = canvas.getContext('2d');
    const scoreEl  = document.getElementById('score');
    const levelEl  = document.getElementById('level');
    const scorePanel = document.getElementById('score-panel');
    const overlay  = document.getElementById('overlay');
    const ovTitle  = document.getElementById('overlay-title');
    const ovSub    = document.getElementById('overlay-sub');
    const btnStart = document.getElementById('btn-start');
    const btnJump  = document.getElementById('btn-jump');
    const btnDuck  = document.getElementById('btn-duck');

    // 고해상도 화면(레티나 등)에서 흐릿하지 않게 실제 픽셀 수를 늘림
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = W * dpr;
    canvas.height = H * dpr;
    ctx.scale(dpr, dpr);

    // =========================================================
    // 3. 게임 상태
    // =========================================================
    // state : 'ready'(시작 전) | 'running'(진행 중) | 'paused'(일시정지) | 'over'(게임 오버)
    let state = 'ready';
    let speed, distance, lastMilestone, runTime, gapLeft;
    let lastKind;                    // 방금 만든 패턴이 끝나는 장애물 종류 ('crate' | 'drone') → 다음 간격 계산용
    let obstacles, clouds, pebbles;
    let rafId = null, lastTime = 0, overAt = 0;

    // 플레이어 : y = 땅에서 얼마나 떠 있는지(0이면 땅), vy = 위로 가는 속도(+가 위)
    const player = { x: 80, y: 0, vy: 0, w: 40, h: 44, onGround: true, ducking: false };

    // 지금 눌려 있는 키
    const keys = { jump: false, down: false };
    let jumpBuffer = 0;              // 착지 직전에 누른 점프를 잠깐 기억 (0.1초) → 조작감 향상

    // =========================================================
    // 4. 유틸
    // =========================================================
    const rand = (min, max) => min + Math.random() * (max - min);

    // 둥근 사각형 그리기 (오래된 브라우저 대비 직접 구현)
    function roundRect(x, y, w, h, r) {
        ctx.beginPath();
        ctx.moveTo(x + r, y);
        ctx.arcTo(x + w, y, x + w, y + h, r);
        ctx.arcTo(x + w, y + h, x, y + h, r);
        ctx.arcTo(x, y + h, x, y, r);
        ctx.arcTo(x, y, x + w, y, r);
        ctx.closePath();
    }

    // 플레이어의 실제 충돌 상자 (화면 좌표)
    function playerBox() {
        return { x: player.x, y: GROUND - player.y - player.h, w: player.w, h: player.h };
    }

    // 장애물의 충돌 상자 : bottom = 땅에서 떠 있는 높이 (상자는 0, 드론은 30)
    function obstacleBox(o) {
        return { x: o.x, y: GROUND - o.bottom - o.h, w: o.w, h: o.h };
    }

    // 두 상자가 겹치는지 (가장자리 4px은 봐줌 → 억울하게 죽는 느낌 줄이기)
    function hit(a, b) {
        const m = 4;
        return a.x + m < b.x + b.w - m && a.x + a.w - m > b.x + m &&
               a.y + m < b.y + b.h - m && a.y + a.h - m > b.y + m;
    }

    // =========================================================
    // 5. 장애물 만들기
    // =========================================================
    // 상자 1개
    function crate(x, w, h) {
        return { kind: 'crate', x, w, h, bottom: 0 };
    }

    // 드론 편대 1줄 : x 위치에 드론 4대를 세로로 쌓음 (땅에서 30px 위부터)
    function droneStack(x) {
        const list = [];
        for (let i = 0; i < STACK_COUNT; i++) {
            list.push({ kind: 'drone', x, w: DRONE_W, h: DRONE_H, bottom: 30 + i * (DRONE_H + DRONE_GAP) });
        }
        return list;
    }

    // 거리에 따라 나올 수 있는 패턴 목록 (이름, 뽑힐 비율)
    function patternPool() {
        const d = distance;
        const pool = [['small', 4], ['tall', 3], ['wide', 2]];
        if (d >= STACK_FROM)  pool.push(['stack', 3]);
        if (d >= PILE_FROM)   pool.push(['pair', 2], ['wide3', 1]);
        if (d >= CONVOY_FROM) pool.push(['convoy', 2]);
        return pool;
    }

    // 비율대로 하나 뽑기 (비율 4 = 비율 1보다 4배 잘 나옴)
    function pickPattern() {
        const pool = patternPool();
        let r = Math.random() * pool.reduce((sum, p) => sum + p[1], 0);
        for (const [name, weight] of pool) {
            if ((r -= weight) < 0) return name;
        }
        return 'small';
    }

    // 패턴을 화면 오른쪽 밖에 만들고, 패턴 전체 폭을 돌려줌 (다음 간격 계산용)
    //  lastKind 에 마지막 장애물 종류를 기록 (드론 뒤에는 숙였다 일어나는 짧은 간격을 씀)
    function spawnPattern() {
        const x = W + 20;
        let parts;
        switch (pickPattern()) {
            case 'tall':   parts = [crate(x, 26, 52)]; break;                         // 높은 상자
            case 'wide':   parts = [crate(x, 52, 34)]; break;                         // 넓은 상자 (2칸)
            case 'wide3':  parts = [crate(x, 78, 34)]; break;                         // 아주 넓은 상자 (3칸) → 길게 점프
            case 'pair':   parts = [crate(x, 26, 34), crate(x + 86, 26, 34)]; break;  // 상자 2개 (한 번에 넘을 수 있는 간격)
            case 'stack':  parts = droneStack(x); break;                              // 드론 편대 → 숙이기
            case 'convoy': {                                                          // 드론 행렬 2~3줄 → 오래 숙이기
                const rows = Math.random() < 0.5 ? 2 : 3;
                parts = [];
                for (let i = 0; i < rows; i++) parts.push(...droneStack(x + i * (DRONE_W + 4)));
                break;
            }
            default:       parts = [crate(x, 26, 34)];                                // 작은 상자
        }
        obstacles.push(...parts);
        lastKind = parts[0].kind;
        const right = Math.max(...parts.map(o => o.x + o.w));
        return right - x;
    }

    // 다음 장애물까지의 간격 (앞 장애물 끝 ~ 다음 장애물 시작)
    //  ① 드론 뒤 : 숙인 채 지나가서 일어나 점프할 거리면 충분 → 짧게 (드론 → 상자 콤보)
    //  ② 상자 뒤 : crateGap × (1 ~ 최대배수)
    //     최대배수는 처음 1.8배 → 3000m에서 1.1배까지 줄어듦
    //     → 최고 난이도에서는 착지하자마자 다음 장애물이 옴 (한계 거리의 1~1.1배)
    function nextGap() {
        const progress = Math.min(1, distance / HARDEST_AT);         // 0 ~ 1
        const maxMul = 1.8 - 0.7 * progress;
        const base = lastKind === 'drone' ? duckGap() : crateGap();
        return base * rand(1, maxMul);
    }

    // =========================================================
    // 6. 시작 / 끝 / 일시정지
    // =========================================================
    function reset() {
        speed = START_SPEED;
        distance = 0;
        lastMilestone = 0;
        runTime = 0;
        gapLeft = 500;                       // 시작하자마자 장애물이 나오지 않게
        lastKind = 'crate';
        obstacles = [];
        clouds = [
            { x: 120, y: 50, w: 70 }, { x: 420, y: 80, w: 90 }, { x: 720, y: 40, w: 60 }
        ];
        pebbles = Array.from({ length: 14 }, () => ({ x: rand(0, W), y: rand(6, 26), w: rand(2, 6) }));
        Object.assign(player, { y: 0, vy: 0, w: 40, h: 44, onGround: true, ducking: false });
        keys.jump = keys.down = false;
        jumpBuffer = 0;
        updateHud();
    }

    function start() {
        reset();
        state = 'running';
        overlay.hidden = true;
        GameCommon.hideResult();
        btnStart.blur();                     // 버튼에 포커스가 남으면 Space가 버튼을 또 눌러 버림
        lastTime = performance.now();
        cancelAnimationFrame(rafId);
        rafId = requestAnimationFrame(loop);
    }

    function gameOver() {
        state = 'over';
        overAt = performance.now();
        cancelAnimationFrame(rafId);
        draw();
        const score = Math.floor(distance);
        showOverlay('GAME OVER', `${score.toLocaleString()} m 달렸어요!`, '다시 하기');
        GameCommon.showResult('runner', score);    // 기록 저장 버튼 표시 (game-common.js)
    }

    function togglePause() {
        if (state === 'running') {
            state = 'paused';
            cancelAnimationFrame(rafId);
            showOverlay('일시정지', 'P 키를 누르면 계속합니다', '');
        } else if (state === 'paused') {
            state = 'running';
            overlay.hidden = true;
            lastTime = performance.now();
            rafId = requestAnimationFrame(loop);
        }
    }

    function showOverlay(title, sub, btnText) {
        ovTitle.textContent = title;
        ovSub.textContent = sub;
        btnStart.textContent = btnText;
        btnStart.hidden = !btnText;
        overlay.hidden = false;
    }

    // =========================================================
    // 7. 조작
    // =========================================================
    function pressJump() {
        // 시작 전 / 게임 오버 화면에서는 점프 키 = 시작
        // (게임 오버 직후 0.6초는 무시 → 점프 연타하다 바로 재시작되는 것 방지)
        if (state === 'ready') { start(); return; }
        if (state === 'over') {
            if (performance.now() - overAt > 600) start();
            return;
        }
        if (state !== 'running') return;
        keys.jump = true;
        jumpBuffer = 0.1;
    }

    function releaseJump() {
        keys.jump = false;
        // 위로 올라가는 중에 키를 떼면 속도를 줄여 낮게 점프 (길게 누를수록 높이)
        if (player.vy > JUMP_CUT) player.vy = JUMP_CUT;
    }

    // =========================================================
    // 8. 매 프레임 계산
    // =========================================================
    function update(dt) {
        // 8-1) 속도 증가 + 거리(점수)
        speed += ACCEL * dt;                 // 제한 없이 계속 빨라짐
        distance += speed * dt / PX_PER_M;
        runTime += dt * speed / 45;           // 다리 움직임 애니메이션용

        // 100m마다 점수판 반짝
        const m = Math.floor(distance / 100);
        if (m > lastMilestone) {
            lastMilestone = m;
            scorePanel.classList.remove('flash');
            void scorePanel.offsetWidth;      // 애니메이션 다시 시작시키는 트릭
            scorePanel.classList.add('flash');
        }

        // 8-2) 점프 (땅에 있고, 최근 0.1초 안에 점프를 눌렀으면)
        if (jumpBuffer > 0) jumpBuffer -= dt;
        if (jumpBuffer > 0 && player.onGround) {
            player.vy = JUMP_V;
            player.onGround = false;
            jumpBuffer = 0;
        }

        // 8-3) 중력 / 착지
        if (!player.onGround) {
            player.vy -= GRAVITY * dt;
            player.y += player.vy * dt;
            if (player.y <= 0) {
                player.y = 0;
                player.vy = 0;
                player.onGround = true;
            }
        }

        // 8-4) 숙이기 : 땅에서 ↓ 누르고 있으면 납작해짐 (드론 아래로 통과)
        player.ducking = keys.down && player.onGround;
        player.w = player.ducking ? 52 : 40;
        player.h = player.ducking ? 26 : 44;

        // 8-5) 장애물 이동 + 새로 만들기 + 화면 밖으로 나간 것 지우기
        obstacles.forEach(o => o.x -= speed * dt);
        obstacles = obstacles.filter(o => o.x + o.w > -20);
        gapLeft -= speed * dt;
        if (gapLeft <= 0) {
            const width = spawnPattern();
            gapLeft = width + nextGap();      // 패턴 폭 + 간격만큼 지나면 다음 패턴
        }

        // 8-6) 배경 이동 (구름은 느리게 → 멀리 있는 느낌)
        clouds.forEach(c => {
            c.x -= speed * 0.2 * dt;
            if (c.x + c.w < 0) { c.x = W + rand(0, 200); c.y = rand(30, 100); c.w = rand(50, 100); }
        });
        pebbles.forEach(p => {
            p.x -= speed * dt;
            if (p.x < -10) { p.x = W + rand(0, 60); p.y = rand(6, 26); p.w = rand(2, 6); }
        });

        // 8-7) 충돌 검사
        const pb = playerBox();
        for (const o of obstacles) {
            if (hit(pb, obstacleBox(o))) { gameOver(); return; }
        }

        updateHud();
    }

    function updateHud() {
        scoreEl.textContent = Math.floor(distance).toLocaleString();
        // 속도 단계 : 처음 1단계, 60px/s 빨라질 때마다 +1 (끝없이 올라감)
        levelEl.textContent = 1 + Math.floor((speed - START_SPEED) / SPEED_STEP);
    }

    // =========================================================
    // 9. 그리기
    // =========================================================
    function draw() {
        // 하늘(흰 바탕)
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, W, H);

        // 구름 : 아주 연한 회색 둥근 띠
        ctx.fillStyle = '#eef0f2';
        clouds.forEach(c => { roundRect(c.x, c.y, c.w, 18, 9); ctx.fill(); });

        // 땅 : 회색 선 + 아래 연한 바닥 + 지나가는 자갈
        ctx.fillStyle = '#f7f8f9';
        ctx.fillRect(0, GROUND, W, H - GROUND);
        ctx.fillStyle = '#dcdee1';
        ctx.fillRect(0, GROUND, W, 2);
        ctx.fillStyle = '#e3e5e8';
        pebbles.forEach(p => ctx.fillRect(p.x, GROUND + p.y, p.w, 2));

        // 장애물
        obstacles.forEach(o => (o.kind === 'drone' ? drawDrone(o) : drawCrate(o)));

        // 플레이어
        drawPlayer();
    }

    // 상자 : 주황색 나무 상자 (26px마다 칸 나눔)
    function drawCrate(o) {
        const b = obstacleBox(o);
        for (let x = b.x; x < b.x + b.w - 1; x += 26) {
            ctx.fillStyle = '#ff9f1c';
            roundRect(x, b.y, 26, b.h, 3); ctx.fill();
            ctx.strokeStyle = '#d97f06';
            ctx.lineWidth = 2;
            roundRect(x + 1, b.y + 1, 24, b.h - 2, 3); ctx.stroke();
            // 가운데 X 무늬
            ctx.beginPath();
            ctx.moveTo(x + 5, b.y + 5); ctx.lineTo(x + 21, b.y + b.h - 5);
            ctx.moveTo(x + 21, b.y + 5); ctx.lineTo(x + 5, b.y + b.h - 5);
            ctx.stroke();
        }
    }

    // 드론 : 진회색 몸통 + 빨간 눈 + 돌아가는 프로펠러
    function drawDrone(o) {
        const b = obstacleBox(o);
        ctx.fillStyle = '#505055';
        roundRect(b.x, b.y + 6, b.w, b.h - 6, 8); ctx.fill();
        ctx.fillStyle = '#f04452';
        ctx.beginPath(); ctx.arc(b.x + 10, b.y + 14, 3.5, 0, Math.PI * 2); ctx.fill();
        // 프로펠러 : 시간에 따라 길이가 바뀌어서 도는 것처럼 보임
        const spin = Math.abs(Math.sin(runTime * 3)) * 14 + 4;
        ctx.fillStyle = '#929294';
        ctx.fillRect(b.x + b.w / 2 - 1, b.y + 1, 2, 6);
        ctx.fillRect(b.x + b.w / 2 - spin, b.y, spin * 2, 2);
    }

    // 새싹이 : 초록 둥근 몸 + 눈 + 머리 위 새싹 잎 2장 + 다리
    function drawPlayer() {
        const b = playerBox();
        const dead = state === 'over';

        // 다리 : 달릴 때 번갈아 움직임, 공중에서는 모음
        ctx.fillStyle = '#02a84c';
        if (player.onGround && !dead) {
            const f = Math.floor(runTime) % 2;
            ctx.fillRect(b.x + 8,  GROUND - (f ? 8 : 4), 8, f ? 8 : 4);
            ctx.fillRect(b.x + b.w - 16, GROUND - (f ? 4 : 8), 8, f ? 4 : 8);
        } else {
            ctx.fillRect(b.x + 10, b.y + b.h - 2, 7, 6);
            ctx.fillRect(b.x + b.w - 17, b.y + b.h - 2, 7, 6);
        }

        // 몸 (다리 높이 6px만큼 위로)
        const bodyH = b.h - 6;
        ctx.fillStyle = '#03c75a';
        roundRect(b.x, b.y, b.w, bodyH, 12); ctx.fill();

        // 배 : 연한 초록
        ctx.fillStyle = '#7fe0a8';
        roundRect(b.x + 6, b.y + bodyH * 0.55, b.w - 20, bodyH * 0.35, 6); ctx.fill();

        // 새싹 잎 (숙이면 눕혀짐)
        ctx.fillStyle = '#20c997';
        const cx = b.x + b.w / 2 - 4, top = b.y;
        ctx.beginPath();
        if (player.ducking) {
            ctx.ellipse(cx - 10, top + 2, 10, 4, 0, 0, Math.PI * 2);
        } else {
            ctx.ellipse(cx - 6, top - 6, 7, 4, -0.6, 0, Math.PI * 2);
            ctx.ellipse(cx + 6, top - 6, 7, 4, 0.6, 0, Math.PI * 2);
        }
        ctx.fill();

        // 눈 (진행 방향인 오른쪽에)
        const ex = b.x + b.w - 12, ey = b.y + 12;
        if (dead) {
            // 게임 오버 : X 눈
            ctx.strokeStyle = '#1e1e23';
            ctx.lineWidth = 2;
            ctx.beginPath();
            ctx.moveTo(ex - 4, ey - 4); ctx.lineTo(ex + 4, ey + 4);
            ctx.moveTo(ex + 4, ey - 4); ctx.lineTo(ex - 4, ey + 4);
            ctx.stroke();
        } else {
            ctx.fillStyle = '#fff';
            ctx.beginPath(); ctx.arc(ex, ey, 6, 0, Math.PI * 2); ctx.fill();
            ctx.fillStyle = '#1e1e23';
            ctx.beginPath(); ctx.arc(ex + 2, ey, 3, 0, Math.PI * 2); ctx.fill();
        }
    }

    // =========================================================
    // 10. 게임 루프 (1초에 약 60번)
    // =========================================================
    function loop(time) {
        if (state !== 'running') return;
        // dt : 지난 프레임부터 흐른 시간(초). 탭 전환 후 돌아왔을 때 한꺼번에 튀지 않게 최대 0.05초
        const dt = Math.min((time - lastTime) / 1000, 0.05);
        lastTime = time;

        // 빠를수록 한 프레임에 많이 움직임 → 여러 번으로 쪼개서 계산 (한 번에 최대 MAX_STEP px)
        //  예) 속도 3000px/s, 60fps → 한 프레임 50px → 3번으로 나눠 계산
        //  안 쪼개면 장애물이 한 프레임에 플레이어를 건너뛰어 충돌이 안 잡힐 수 있음
        const steps = Math.max(1, Math.ceil(speed * dt / MAX_STEP));
        for (let i = 0; i < steps && state === 'running'; i++) {
            update(dt / steps);
        }
        if (state !== 'running') return;     // 이번 프레임에 부딪혔으면 끝
        draw();
        rafId = requestAnimationFrame(loop);
    }

    // =========================================================
    // 11. 입력 연결
    // =========================================================
    const JUMP_KEYS = [' ', 'ArrowUp', 'w', 'W', 'ㅈ'];
    const DOWN_KEYS = ['ArrowDown', 's', 'S', 'ㄴ'];

    document.addEventListener('keydown', e => {
        // 입력칸에 글을 쓰는 중이면 무시
        if (e.target instanceof Element && e.target.closest('input, textarea')) return;
        if (JUMP_KEYS.includes(e.key) || DOWN_KEYS.includes(e.key)) e.preventDefault();   // 화면 스크롤 방지

        if (e.key === 'p' || e.key === 'P' || e.key === 'ㅔ') { togglePause(); return; }
        if (e.repeat) return;                 // 꾹 누를 때 생기는 반복 입력 무시

        if (JUMP_KEYS.includes(e.key)) pressJump();
        if (DOWN_KEYS.includes(e.key)) keys.down = true;
    });

    document.addEventListener('keyup', e => {
        if (JUMP_KEYS.includes(e.key)) releaseJump();
        if (DOWN_KEYS.includes(e.key)) keys.down = false;
    });

    // 화면 터치/클릭 = 점프
    canvas.addEventListener('pointerdown', e => { e.preventDefault(); pressJump(); });
    canvas.addEventListener('pointerup', releaseJump);
    canvas.addEventListener('pointerleave', releaseJump);

    // 휴대폰용 버튼
    if (btnJump) {
        btnJump.addEventListener('pointerdown', e => { e.preventDefault(); pressJump(); });
        btnJump.addEventListener('pointerup', releaseJump);
        btnJump.addEventListener('pointerleave', releaseJump);
    }
    if (btnDuck) {
        btnDuck.addEventListener('pointerdown', e => { e.preventDefault(); keys.down = true; });
        btnDuck.addEventListener('pointerup', () => keys.down = false);
        btnDuck.addEventListener('pointerleave', () => keys.down = false);
    }

    // 다른 창/탭으로 가면 자동 일시정지
    window.addEventListener('blur', () => {
        keys.jump = keys.down = false;
        if (state === 'running') togglePause();
    });

    btnStart.addEventListener('click', start);

    // =========================================================
    // 12. 첫 화면
    // =========================================================
    reset();
    draw();
    showOverlay('점프 러너', 'Space · ↑ 점프 (길게 = 높이) · ↓ 숙이기 · P 일시정지', '게임 시작');
})();