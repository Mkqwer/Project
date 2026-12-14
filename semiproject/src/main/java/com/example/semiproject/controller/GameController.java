package com.example.semiproject.controller;
 
import java.util.HashMap;
import java.util.Map;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
 
import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.dto.RankDTO;
import com.example.semiproject.dto.ScoreDTO;
import com.example.semiproject.service.GameService;
 
import jakarta.servlet.http.HttpSession;
 
@Controller
@RequestMapping("/game")
public class GameController {
 
    @Autowired
    private GameService gameService;
 
//    미니게임 목록 GET /game
    @GetMapping("")
    public String list() {
        return "game/list";
    }
 
//    랭킹 GET /game/rank?type=number  (type이 없으면 number)
//    랭킹 GET /game/rank?type=number&page=1  (type이 없으면 number, page가 없으면 1)
//    Spring은 고정 주소(/rank)를 {변수} 주소보다 먼저 찾기 때문에 /{type}과 겹치지 않음
    @GetMapping("/rank")
    public String rank(@RequestParam(value = "type", defaultValue = "number") String type,
                       @RequestParam(value = "page", defaultValue = "1") int page,
                       HttpSession session, Model model) {
        if (!gameService.isValidGame(type)) {
            return "redirect:/game/rank";
        }
 
        int size = 10;        // 한 페이지에 표시할 순위 수 (TOP 10씩)
        int blockSize = 5;    // 페이지 번호를 한 번에 몇 개씩 보여줄지 (1~5, 6~10 ...)
 
//        전체 페이지 수 (기록이 없어도 최소 1페이지)
        int totalCount = gameService.getRankCount(type);
        int totalPages = (int) Math.ceil((double) totalCount / size);
        if (totalPages == 0) {
            totalPages = 1;
        }
 
//        주소창에 page=0, page=999처럼 범위 밖 값이 들어와도 안전하게
        if (page < 1) page = 1;
        if (page > totalPages) page = totalPages;
 
        int offset = (page - 1) * size;
 
//        페이지 번호 묶음 : 3페이지면 1~5, 7페이지면 6~10
        int startPage = ((page - 1) / blockSize) * blockSize + 1;
        int endPage = Math.min(startPage + blockSize - 1, totalPages);
 
        model.addAttribute("games", gameService.getGames());   // 탭 목록
        model.addAttribute("type", type);
        model.addAttribute("gameName", gameService.getGameName(type));
        model.addAttribute("unit", gameService.getUnit(type));
        model.addAttribute("rankList", gameService.getRankPage(type, offset, size));
        model.addAttribute("totalCount", totalCount);  // 참가 인원 (화면 오른쪽 위 큰 숫자)
        model.addAttribute("offset", offset);          // 순위 번호 = offset + 몇 번째
        model.addAttribute("page", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);
 
//        내 순위 : 로그인했으면 내 게임별 기록 중에서 지금 보는 게임 것만 꺼냄
//        (기록이 없거나 비로그인이면 myRecord = null → 화면에서 안내 문구 표시)
        RankDTO myRecord = null;
        MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
        if (loginMember != null) {
            for (RankDTO r : gameService.getMyRecords(loginMember.getMemberId())) {
                if (type.equals(r.getGameType())) {
                    myRecord = r;
                    break;
                }
            }
        }
        model.addAttribute("myRecord", myRecord);
 
        return "game/rank";
    }
 
//    게임 플레이 GET /game/number, /game/reaction, /game/tetris
    @GetMapping("/{type}")
    public String play(@PathVariable("type") String type, HttpSession session, Model model) {
//        없는 게임 주소로 들어오면 목록으로
        if (!gameService.isValidGame(type)) {
            return "redirect:/game";
        }
//        로그인 상태면 내 최고 기록을 화면에 표시
        MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
        if (loginMember != null) {
            model.addAttribute("myBest", gameService.getMyBest(type, loginMember.getMemberId()));
        }
        return "game/" + type;   // templates/game/number.html 등
    }
 
//    점수 저장 POST /game/score  (AJAX, JSON)
 
    @PostMapping("/score")
    @ResponseBody
    public Map<String, Object> saveScore(@RequestBody ScoreDTO scoreDTO, HttpSession session) {
 
        Map<String, Object> result = new HashMap<>();
 
//        1) 로그인 여부 확인
//           화면에서 버튼을 숨겨도 주소로 직접 요청할 수 있으므로 서버에서 반드시 확인
        MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
        if (loginMember == null) {
            result.put("success", false);
            result.put("message", "로그인 후 기록을 저장할 수 있어요.");
            return result;
        }
 
//        2) 게임 종류, 점수 범위 확인
        if (!gameService.isValidGame(scoreDTO.getGameType())
                || !gameService.isValidScore(scoreDTO.getGameType(), scoreDTO.getScore())) {
            result.put("success", false);
            result.put("message", "올바르지 않은 기록입니다.");
            return result;
        }
 
//        3) 회원 번호는 브라우저가 보낸 값이 아니라 세션에서 꺼내서 설정
//           (요청으로 받으면 다른 사람 이름으로 점수를 저장할 수 있음)
        scoreDTO.setMemberId(loginMember.getMemberId());
        gameService.saveScore(scoreDTO);
 
//        4) 성공 응답 + 갱신된 내 최고 기록
        result.put("success", true);
        result.put("myBest", gameService.getMyBest(scoreDTO.getGameType(), loginMember.getMemberId()));
        return result;
    }
}