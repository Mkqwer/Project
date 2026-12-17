package com.example.semiproject.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.semiproject.dto.BoardDTO;
import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.service.BoardService;
import com.example.semiproject.service.LikeService;

import jakarta.servlet.http.HttpSession;

@Controller
@RestController
public class LikeController {
	
	@Autowired
	private LikeService likeService;
	@Autowired
	private BoardService boardService;
	
	@PostMapping("/board/like/{boardId}")
	public Map<String, Object> toggleLike(@PathVariable("boardId") int boardId,
										  HttpSession session)
	{
		Map<String, Object> result = new HashMap<>();
		
//		1) 로그인 확인
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		if(loginMember == null)
		{
//			로그인 안 된 상태 - 실패 응답 반환
//			{"success" : false, "message" : "로그인이 필요합니다."}
			result.put("success", false);
			result.put("message", "로그인이 필요합니다.");
			return result;
		}
		
//		2) 게시글이 실제로 있는지 확인 (삭제여부확인)
		BoardDTO board = boardService.getBoardById(boardId);
		if(board == null)
		{
			result.put("success", false);
			result.put("message", "삭제된 게시글 입니다");
			return result;
		}
		
//		3) 토글 처리
		boolean liked = likeService.toggleLike(boardId, loginMember.getMemberId());
		
		result.put("success", true);
		result.put("liked", liked);
		result.put("likeCount", likeService.getLikeCount(boardId));
		
		return result;
	}
	
}
