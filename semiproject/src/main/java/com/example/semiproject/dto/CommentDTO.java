package com.example.semiproject.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CommentDTO {
	
	private int commentId;
	private String commentContent;	// 댓글 내용
	private String commentDate;		// 작성 날짜
	private int boardId;		// 어떤 게시글의 댓글인지(FK)
	private int memberId;		// 댓글 작성자 번호(FK)
	
	// JOIN으로 가져오는 필드 - 댓글 작성자 아이디
	private String memberLoginId;
}
