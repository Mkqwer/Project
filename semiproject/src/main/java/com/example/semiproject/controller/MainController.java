package com.example.semiproject.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.semiproject.dto.BoardDTO;
import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.dto.RankDTO;
import com.example.semiproject.service.BoardService;
import com.example.semiproject.service.GameService;
import com.example.semiproject.service.HotBoardService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/main")
public class MainController {

    @Autowired
    private BoardService boardService;
    @Autowired
    private GameService gameService;
//    화제의 글 계산
    @Autowired
    private HotBoardService hotBoardService;

//    메인 화면 GET /main  (비회원 포함 누구나)
    @GetMapping
    public String main(HttpSession session, Model model) {

//        화제의 글 : 최근 6시간 동안 가장 많이 조회된 글
//        1) 메모리 기록으로 글번호 + 최근 조회 수 계산
//        2) 글번호로 게시글 정보(제목, 작성자, 조회수, 좋아요 수) 가져오기
//        -> 기록이 없거나 그 사이 삭제된 글이면 hotPost를 안 넣음
//           => main.html이 hotPost == null 이라 사이트 소개 배너를 대신 보여줌
        HotBoardService.Hot hot = hotBoardService.findHot();
        if (hot != null) {
            BoardDTO hotPost = boardService.getBoardById(hot.getBoardId());
            if (hotPost != null) {
                model.addAttribute("hotPost", hotPost);
                model.addAttribute("hotCount", hot.getCount());   // 최근 6시간 조회 수
            } else {
            	hotBoardService.remove(hot.getBoardId());         // DB에 없는 글 기록은 정리
            }
        }
        model.addAttribute("hotHours", HotBoardService.WINDOW_HOURS);

//        최신글 5개, 인기글(좋아요순) 5개
        model.addAttribute("latestList", boardService.getNewList(5));
        model.addAttribute("popularList", boardService.getPopularList(5));

//        랭킹 : 게임별 TOP 5 (화면에서 20초마다 테트리스 → 점프 러너 → 숫자 → 반응속도 순서로 전환)
//        LinkedHashMap : 넣은 순서가 유지돼서 화면 탭 순서도 이대로 나옴
        Map<String, List<RankDTO>> rankMap = new LinkedHashMap<>();
        Map<String, String> units = new LinkedHashMap<>();
        for (String type : List.of("tetris", "runner", "number", "reaction")) {
            rankMap.put(type, gameService.getRank(type, 5));
            units.put(type, gameService.getUnit(type));
        }
        model.addAttribute("rankMap", rankMap);
        model.addAttribute("units", units);
        model.addAttribute("games", gameService.getGames());

//        내 게임 기록 : 로그인한 경우에만
        MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
        if (loginMember != null) {
            model.addAttribute("myRecords", gameService.getMyRecords(loginMember.getMemberId()));
        }

        return "main/main";   // templates/main/main.html
    }
}