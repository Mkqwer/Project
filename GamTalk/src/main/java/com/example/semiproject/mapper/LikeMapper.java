package com.example.semiproject.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.semiproject.dto.BoardDTO;

@Mapper
public interface LikeMapper {
//	게시글에 좋아여 눌렀는지 여부 (0 또는 1)
	public int countMyLike(@Param("boardId") int boardId,
				    	   @Param("memberId") int memberId);
	
//	좋아요 추가
	public void insertLike(@Param("boardId") int boardId,
	    	   			   @Param("memberId") int memberId);
	
//	좋아요 취소
	public void deleteLike(@Param("boardId") int boardId,
						   @Param("memberId") int memberId);
	
//	게시글 전체 좋아요
	public int countByBoardLike(@Param("boardId") int boardId);
	
//	마이페이지에서 내가 좋아요 누른 게시글 목록
	List<BoardDTO> selectMyLikes(@Param("memberId") int memberId);
}
