package com.example.semiproject.service;

import java.util.ArrayList;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

import org.springframework.stereotype.Service;

//    화제의 글 : 최근 N시간 동안 조회(중복 제외)가 가장 많은 글 1개
//    DB 테이블 없이 메모리(Map)에 조회 시각만 기록 → 서버를 재시작하면 기록은 사라짐
@Service
public class HotBoardService {

//    몇 시간 안의 조회만 셀지 (화면에 "최근 6시간" 표시할 때도 사용)
    public static final int WINDOW_HOURS = 6;
    private static final long WINDOW_MS = WINDOW_HOURS * 60L * 60L * 1000L;

//    게시글 번호 → 조회 시각 목록 (오래된 것이 앞, 최신이 뒤)
//    @Service는 서버에 1개만 만들어지므로 모든 사용자가 같은 Map을 공유
//    → 여러 요청이 동시에 와도 안전한 ConcurrentHashMap / ConcurrentLinkedDeque 사용
    private final Map<Integer, Deque<Long>> views = new ConcurrentHashMap<>();

//    조회 1회 기록 (BoardController.detail에서 처음 본 글일 때만 호출)
    public void recordView(int boardId) {
//        compute : 같은 글 번호에 대한 작업을 한 번에 하나씩 처리 (동시에 들어와도 안 꼬임)
        views.compute(boardId, (id, q) -> {
            if (q == null) {
                q = new ConcurrentLinkedDeque<>();
            }
            q.addLast(System.currentTimeMillis());
            return q;
        });
    }

//    화제의 글 찾기 : 없으면 null
    public Hot findHot() {
        long cutoff = System.currentTimeMillis() - WINDOW_MS;
        Hot best = null;

//        키 목록을 복사해서 돌림 (도는 중에 다른 요청이 Map을 바꿔도 안전)
        for (Integer boardId : new ArrayList<>(views.keySet())) {
            Deque<Long> q = views.computeIfPresent(boardId, (id, d) -> {
//                N시간보다 오래된 기록은 앞에서부터 버림
                while (!d.isEmpty() && d.peekFirst() < cutoff) {
                    d.pollFirst();
                }
//                null을 돌려주면 Map에서 그 글 자체가 지워짐 (메모리 정리)
                return d.isEmpty() ? null : d;
            });
            if (q == null) {
                continue;
            }

            int count = q.size();
            Long last = q.peekLast();
            long lastViewed = (last == null) ? 0 : last;

//            조회 수가 더 많으면 교체, 같으면 더 최근에 조회된 글로
            if (best == null || count > best.getCount()
                    || (count == best.getCount() && lastViewed > best.getLastViewed())) {
                best = new Hot(boardId, count, lastViewed);
            }
        }
        return best;
    }

//    글이 삭제되면 기록도 지움 (BoardController.delete, MainController에서 호출)
    public void remove(int boardId) {
        views.remove(boardId);
    }

//    결과를 담는 작은 상자 : 글 번호, 최근 N시간 조회 수, 마지막 조회 시각
    public static class Hot {
        private final int boardId;
        private final int count;
        private final long lastViewed;

        public Hot(int boardId, int count, long lastViewed) {
            this.boardId = boardId;
            this.count = count;
            this.lastViewed = lastViewed;
        }

        public int getBoardId() { return boardId; }
        public int getCount() { return count; }
        public long getLastViewed() { return lastViewed; }
    }
}