package com.example.semiproject.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.semiproject.dto.CommentDTO;
import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.service.CommentService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/comment")
public class CommentController {
	
	@Autowired
	private CommentService commentService;
	
//	댓글 등록 POST /comment/insert
//	@RequestBody - 브라우저가 JSON형식으로 보낸 데이터를 CommentDTO객체에 자동으로 담음
//				   (기존 컨트롤러에서는 HTML폼에서 데이터를 받음)
//				   (AJAX로 JSON을 보낼때는 @RequestBody 사용)
//	@ResponseBody - 이 메서드는 반환값(Map)을 JSON으로 변환해서 응답으로 보냄
//	                기존 컨트롤러 처럼 화면(HTML)이름을 반환하지 않음
	
	@PostMapping("/insert")
	@ResponseBody
	public Map<String, Object> insert(@RequestBody CommentDTO commentDTO,
										HttpSession session){
//		응답으로 보낼 데이터를 담을 Map을 생성
//		: 키(문자열) : 값(아무 타입)
		Map<String, Object> result = new HashMap<>();
		
//		1) 로그인 여부 확인
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		if(loginMember == null)
		{
//			로그인 안 된 상태 - 실패 응답 반환
//			{"success" : false, "message" : "로그인이 필요합니다."}
			result.put("success", false);
			result.put("message", "로그인이 필요합니다.");
			return result;
		}
		
//      빈 댓글 방지 (공백만 입력한 경우 포함)
      if(commentDTO.getCommentContent() == null
              || commentDTO.getCommentContent().trim().isEmpty()) {
          result.put("success", false);
          result.put("message", "댓글 내용을 입력해 주세요.");
          return result;
      }
		
//		2) 댓글 작성자 번호를 세션에 꺼내 설정
		commentDTO.setMemberId(loginMember.getMemberId());
		
//		3) DB에 댓글 추가(insertComment 후 commentDTO.commentId에 생성된 PK 저장됨)
		commentService.insertComment(commentDTO);
		
//		4) 화면에 표시할 작성자 아이디를 댓글 DTO에 추가
		commentDTO.setMemberLoginId(loginMember.getMemberLoginId());
		
//		5) 작성 시간 설정
//		COMMENT_DATE는 DB에서 자동으로 저장되지만
//		AJAX응답으로는 DB에서 조회하지 않고 현재 시간을 직접 사용
		String now = LocalDateTime.now()
				.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
		commentDTO.setCommentDate(now);
		
//		6) 성공 응답 반환
		result.put("success", true);
		result.put("comment", commentDTO);
		return result;
	}
	
//	댓글 삭제 POST /comment/delete/1
	
//	@ResponseBody - JSON 형태로 응답을 반환
	@PostMapping("/delete/{commentId}")
	@ResponseBody
	public Map<String, Object> delete(@PathVariable("commentId") int commentId,
									 HttpSession session){
		
		Map<String, Object> result = new HashMap<>();
		
//		로그인 여부 확인
//		if(session.getAttribute("loginMember") == null) {
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
        if(loginMember == null) {
//			{"success":false, "message" : "로그인이 필요합니다."}
			result.put("success", false);
			result.put("message", "로그인이 필요합니다.");
			return result;
		}
		
//      작성자 본인인지 확인
//      [삭제 버튼은 본인 댓글에만 보이지만]
//      개발자 도구로 /comment/delete/다른댓글번호 를 직접 요청하면
//      남의 댓글도 지울 수 있으므로 서버에서 반드시 확인
      CommentDTO comment = commentService.getCommentById(commentId);
      if(comment == null || comment.getMemberId() != loginMember.getMemberId()) {
          result.put("success", false);
          result.put("message", "본인이 작성한 댓글만 삭제할 수 있습니다.");
          return result;
      }
        
//		DB에서 댓글 삭제
		commentService.deleteComment(commentId);
		
//		성공 응답 반환
//		{"success" : true}
		result.put("success", true);
		return result;
		
	}
	
}
