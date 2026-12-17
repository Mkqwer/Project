package com.example.semiproject.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.semiproject.dto.BoardDTO;
import com.example.semiproject.dto.CommentDTO;
import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.service.BoardService;
import com.example.semiproject.service.CommentService;
import com.example.semiproject.service.HotBoardService;
import com.example.semiproject.service.LikeService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/board")
public class BoardController {
	
	@Autowired
	private BoardService boardService;
	@Autowired
	private CommentService commentService;
	@Autowired
	private LikeService likeService;
//	화제의 글 : 조회 기록용
	@Autowired
	private HotBoardService hotBoardService;
	
//	화제의 글 : 같은 사람이 같은 글을 다시 열었을 때 다시 기록하기까지 기다리는 시간 (10분)
//	(조회수와는 상관없음 - 조회수는 매번 + 1)
	private static final long HOT_COOLDOWN_MS = 10 * 60 * 1000L;
	
//	게시글 목록 GET /board/list/keyword="검색어"
//	@RequestParam(defaultValue="") - URL에 ?keyword가 없으면 빈 문자열 사용
//	@RequestParam(defaultValue="1") - URL에 ?page가 없으면 자동으로 1 사용
	@GetMapping("/list")
	public String list(Model model,
					   @RequestParam(name = "keyword", defaultValue="") String keyword,
					   @RequestParam(name = "page", defaultValue="1") int page) {
		
		int size = 10; // 한 페이지에 표시할 게시글 수
		int offset = (page - 1) * size; // OFFSET 계산
//		(1페이지 : 0, 2페이지 : 10, 3페이지 : 20, ...)
		
//		게시글 목록 가져오기
		List<BoardDTO> boardList = boardService.getBoardList(keyword, offset, size);
		
//		전체 페이지 수 계산
//		ex) 게시글 : 25개 / 10 = 2.5 -> 올림 => 3페이지 필요
		int totalCount = boardService.getBoardCount(keyword);
		int totalPages = (int)Math.ceil((double)totalCount / size);
//		(int) 강제 형변환 : Math.ceil() 결과는 double타입이므로 int로 변환
//		+) 게시글 0개일때도 최소 1페이지 표시
		if(totalPages == 0) {
			totalPages = 1;
		}
		
//		model.addAttribute("키", 값) - HTML파일에서 ${키}로 꺼내 쓸 수 있게 전달
		model.addAttribute("boardList", boardList);
		model.addAttribute("keyword", keyword); // 검색어를 화면 유지용으로 전달
		model.addAttribute("currentPage", page); // 현재 페이지를 전달
		model.addAttribute("totalPages", totalPages); // 전체 페이지를 전달
		
		return "board/list";
	}

//	게시글 상세보기 GET /board/detail/1
	@GetMapping("/detail/{boardId}")
	public String detail(@PathVariable("boardId") int boardId,
						 Model model, HttpSession session) {
		
//		상세보기를 열 때마다 조회수 + 1 (처음 보든 다시 보든, 새로고침해도 매번)
//		-> 조회수 증가와 게시글을 따로 호출하는 이유
//		   : 먼저 조회수를 올린 뒤 최신 조회수가 반영된 데이터를 가져오기 위해
		boardService.incrementHit(boardId);
		
		BoardDTO board = boardService.getBoardById(boardId);
		
//		없는 게시글 번호로 들어온 경우(삭제된 글) 목록으로 돌려보냄
		if(board == null)
		{
			return "redirect:/board/list";
		}
		
//		[화제의 글 기록은 중복을 막음]
//		조회수는 매번 오르지만, 화제의 글까지 매번 기록하면
//		새로고침 연타만으로 아무 글이나 화제의 글이 될 수 있음
//		-> 세션에 "이 글을 화제 기록에 마지막으로 넣은 시각"(hotViewTimes)을 보관
//		-> 처음 보거나 10분이 지났을 때만 화제의 글 기록
		@SuppressWarnings("unchecked")
		Map<Integer, Long> hotViewTimes = (Map<Integer, Long>)session.getAttribute("hotViewTimes");
		if(hotViewTimes == null)
		{
			hotViewTimes = new HashMap<>();
			session.setAttribute("hotViewTimes", hotViewTimes);
		}
		
		long now = System.currentTimeMillis();
		Long lastView = hotViewTimes.get(boardId);   // 처음 보는 글이면 null
		if(lastView == null || now - lastView >= HOT_COOLDOWN_MS)
		{
			hotViewTimes.put(boardId, now);          // 기록한 시각 갱신
			hotBoardService.recordView(boardId);     // 화제의 글 : "언제 조회됐는지" 메모리에 기록
		}
		
		model.addAttribute("board", board);
		
//		좋아요 기본 상태 안누름(비로그인 포함)
		boolean liked = false;
		
//		해당 게시글의 댓글 불러오기
//		: 상세 페이지 첫 로딩시 기존 댓글을 화면에 표시
//		  이후 댓글 등록, 삭제는 AJAX로 처리해서 새로고침 없이 반영
		List<CommentDTO> commentList = commentService.getCommentsByBoardId(boardId);
		model.addAttribute("commentList", commentList);
		
//		로그인한 회원이 상세페이지로 들어온 경우
//		-> 세션에 로그인한 멤버의 MemberDTO가 있는 경우
		if(session.getAttribute("loginMember") != null) 
		{
//			로그인한 회원의 memberId 꺼내기
//			-> Model에 로그인 회원 번호를 담아 화면에 전달
			MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
			int loginMemberId = loginMember.getMemberId();
			model.addAttribute("loginMemberId", loginMemberId);
			
//			로그인 한 회원이 좋아요 눌렀는지 여부
			liked = likeService.isLiked(boardId, loginMemberId);
		}
		model.addAttribute("liked", liked);
		
		return "board/detail";
	}
	
//	게시글 작성 폼으로 이동 GET /board/write(로그인 필요)
	@GetMapping("/write")
	public String writeForm(HttpSession session) {
		
//		로그인이 되지 않았을 경우, 로그인 페이지로 이동
		if(session.getAttribute("loginMember") == null) {
			return "redirect:/member/login";
		}
		
		return "board/write";
	}
	
	// 게시글 작성 POST /board/write
	@PostMapping("/write")
	public String write(BoardDTO boardDTO, HttpSession session) {
//		로그인 회원 정보 꺼내기
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		
//		로그인이 되어 있지 않은 경우 로그인 페이지로 돌려보내기
		if(loginMember == null)
		{
			return "redirect:/member/login";
		}

//		작성자 번호를 세션에서 꺼내 DTO에 설정
//		[왜 폼에서 작성자 번호를 받지 않는지??]
//		HTML 폼 데이터는 브라우저 개발자 도구로 쉽게 변조할 수 있다
//		따라서 작성자 번호처럼 중요한 값은 반드시 서버(세션)에서 직접 가져와 설정하는 것이
//		안전한 방식이다
		boardDTO.setMemberId(loginMember.getMemberId());
		boardService.insertBoard(boardDTO);
		
//		추가된 후 게시글 목록 페이지로 이동
		return "redirect:/board/list";
	}

//	게시글 수정 페이지 이동 GET /board/update/1 (로그인 + 작성자만)
	@GetMapping("/update/{boardId}")
	public String updateForm(@PathVariable("boardId") int boardId,
							HttpSession session, Model model) {
//		세션에서 로그인 회원 정보 꺼내기
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		
//		1) 로그인 확인
		if(loginMember == null) { // 로그인이 안된 상태
			return "redirect:/member/login";
		}
		
//		2) 기존 게시글 정보 가져오기
		BoardDTO board = boardService.getBoardById(boardId);
		
//		없는 게시글이면 목록으로
		if(board == null)
		{
			return "redirect:/board/list";
		}
//		3) 작성자 확인 : 로그인 회원 번호와 게시글 작성자 번호 비교
//		다르면 수정 권한 없음 -> 상세보기로 돌려보냄
		if(board.getMemberId() != loginMember.getMemberId()) {
			return "redirect:/board/detail/" + boardId;
		}
		
//		4) 해당 게시글 정보를 Model에 넣고 수정 페이지로 보내기
		model.addAttribute("board", board);
		return "board/update";
	}
	
//	수정 처리 POST /board/update/{boardId}
	@PostMapping("/update/{boardId}")
	public String update(@PathVariable("boardId") int boardId,
						BoardDTO boardDTO, HttpSession session) {
		
//		작성자 본인인지 DB에서 한번 더 확인
//		[GET 요청에서도 확인했는데 또 함]
//			GET /board/update/{id}에서 체크했지만,
//			브라우저 개발자 도구로 직접 POST 요청을 보내면 GET 체크를 우회할 수 있다
//			보안 원칙 : 화면에서 막는 것만으로는 충분하지 않다. 
//				 	  서버가 항상 최종 판단을 해야한다
		
//		세션에서 로그인 회원 정보 꺼내기
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		
//		1) 로그인 확인
		if(loginMember == null) { // 로그인이 안된 상태
			return "redirect:/member/login";
		}
//		
//		2) 기존 게시글 정보 가져오기
		BoardDTO board = boardService.getBoardById(boardId);
		
//		없는 게시글이면 목록으로
		if(board == null)
		{
			return "redirect:/board/list";
		}
		
//		3) 작성자 확인 : 로그인 회원 번호와 게시글 작성자 번호 비교
//		다르면 수정 권한 없음 -> 상세보기로 돌려보냄
		if(board.getMemberId() != loginMember.getMemberId()) {
			return "redirect:/board/detail/" + boardId;
		}
		
//		URL의 boardId를 DTO에 세팅 
		boardDTO.setBoardId(boardId);
		boardService.updateBoard(boardDTO);
//		수정 완료 후 해당 게시글 상세페이지로 이동
		return "redirect:/board/detail/" + boardId;
		
	}
	
//	게시글 삭제 POST /board/delete/1 (로그인 + 작성자만)
//	(1) 로그인 확인 -> (2) 작성자 확인 -> (3) 삭제
//	[삭제를 GET방식이 아닌 POST로 하는 이유]
//		GET 방식이면 <a href="/board/delete/1"> 링크 하나로 삭제가 실행된다
//		카톡 링크 미리보기처럼 URL을 방문하는 것만으로도 기록이 남아 삭제될 수 있어
//		위험하다 POST 방식은 <form method="post">를 통해서만 요청 가능하므로
//		더 안전하다
	@PostMapping("/delete/{boardId}")
	public String delete(@PathVariable("boardId") int boardId,
			 			 HttpSession session) {
		
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		if(loginMember == null)
		{
			return "redirect:/member/login";
		}
		
		BoardDTO board = boardService.getBoardById(boardId);
		
		if(board == null) {
			return "redirect:/board/list";
		}
		
		if(board.getMemberId() != loginMember.getMemberId()) {
			return "redirect:/board/detail/" + boardId;
		}
		
		boardService.deleteBoard(boardId);
		
//		화제의 글 기록에서도 삭제 (삭제된 글이 화제의 글로 뽑히지 않게)
		hotBoardService.remove(boardId);
		
		return "redirect:/board/list";
	}
	
}