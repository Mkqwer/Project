package com.example.semiproject.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

//BOARD 테이블 1개의 행의 데이터를 담는 클래스
@Data
@NoArgsConstructor
public class BoardDTO {
	
	private int boardId;
	private String boardTitle;		// 게시글 제목
	private String boardContent;	// 게시글 내용
	private int boardHit;			// 게시글 조회수
	private String boardDate;		// 작성날짜
	private int memberId;			// 작성자 번호

//	DB컬럼에는 없지만 JOIN으로 가져올 필드
	private String memberLoginId;	// 작성자 아이디
//	BOARD 테이블 컬럼은 아니지만
//	SQL에서 MEMBER테이블과 JOIN해 가져오는 값
	
//	BOARD_LIKE 테이블에서 COUNT로 가져오는 값
	private int likeCount;
	
}
