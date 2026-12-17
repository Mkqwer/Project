package com.example.semiproject.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.semiproject.dto.CommentDTO;

@Mapper
public interface CommentMapper {

//	댓글 목록 : 특정 게시글의 댓글을 오래된 순으로 조회
//	-> 게시글 상세 페이지 로딩시 사용
	List<CommentDTO> selectByBoardId(@Param("boardId") int boardId);
	
//	댓글 등록 : 새 댓글 삽입
//	-> AJAX 등록 요청 시 사용
	void insertComment(CommentDTO commetDTO);
	
//	댓글 삭제 : 댓글 번호(commentId)에 해당하는 행 삭제
//	-> AJAX 삭제 요청 시 사용
	void deleteComment(@Param("commentId") int commentId);
	
//  댓글 1개 조회 : 삭제 전 작성자 확인용
  CommentDTO selectById(@Param("commentId") int commentId);
  
//  내가 쓴 댓글 : 최신순 (마이페이지용)
  List<CommentDTO> selectByMemberId(@Param("memberId") int memberId);
	
}
