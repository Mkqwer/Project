package com.example.semiproject.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.service.BoardService;
import com.example.semiproject.service.CommentService;
import com.example.semiproject.service.GameService;
import com.example.semiproject.service.LikeService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/mypage")
public class MypageController {

    @Autowired
    private BoardService boardService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private LikeService likeService;
    @Autowired
    private GameService gameService;

//    마이페이지 GET /mypage?page=1
//    page : 내가 쓴 게시글의 페이지 번호 (없으면 1페이지)
    @GetMapping
    public String mypage(@RequestParam(name = "page", defaultValue = "1") int page,
                         HttpSession session, Model model) {

        MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
        if (loginMember == null) {
            return "redirect:/member/login";
        }
        int memberId = loginMember.getMemberId();   // 항상 세션 기준 (URL로 남의 마이페이지를 못 보게)

        model.addAttribute("member", loginMember);

//        ===== 내가 쓴 게시글 : 10개씩 페이지 나누기 =====
        int size = 10;                                        // 한 페이지에 10개
        int boardCount = boardService.getMyBoardCount(memberId);   // 내가 쓴 글 전체 개수
        int totalPages = (int) Math.ceil((double) boardCount / size);
        if (totalPages == 0) {
            totalPages = 1;                                   // 글이 0개여도 1페이지는 있음
        }

//        주소창에 ?page=-3 이나 ?page=999 처럼 이상한 값을 넣어도
//        1 ~ 마지막 페이지 사이로 맞춰 줌
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }

        int offset = (page - 1) * size;                       // 1페이지 0, 2페이지 10, 3페이지 20 ...

//        아래 페이지 번호는 5개씩 묶어서 표시
//        ex) 7페이지면 6 7 8 9 10 이 보이도록 startPage = 6, endPage = 10
        int blockSize = 5;
        int startPage = ((page - 1) / blockSize) * blockSize + 1;
        int endPage = Math.min(startPage + blockSize - 1, totalPages);

        model.addAttribute("myBoards", boardService.getMyBoardPage(memberId, offset, size));
        model.addAttribute("boardCount", boardCount);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);

//        ===== 댓글 / 좋아요 / 게임 기록 =====
        model.addAttribute("myComments", commentService.getMyComments(memberId)); // 내가 쓴 댓글
        model.addAttribute("myLikes", likeService.getMyLikes(memberId));          // 좋아요 누른 글
        model.addAttribute("myScores", gameService.getMyRecords(memberId));       // 게임별 최고 기록 + 순위

//        게임 이름("테트리스")과 단위("점")를 화면에 하드코딩하지 않도록 맵으로 전달
        Map<String, String> games = gameService.getGames();
        Map<String, String> units = new LinkedHashMap<>();
        for (String type : games.keySet()) {
            units.put(type, gameService.getUnit(type));
        }
        model.addAttribute("games", games);
        model.addAttribute("units", units);

        return "mypage/mypage";
    }
}