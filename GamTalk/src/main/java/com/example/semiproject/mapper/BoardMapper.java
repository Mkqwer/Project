package com.example.semiproject.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.semiproject.dto.BoardDTO;

@Mapper
public interface BoardMapper {
	
//	게시글 목록
//	keyword - 검색어(빈 문자열이면 전체 게시글 목록 반환)
//	offest - SQL 조회 시작 위치(1페이지 : 0, 2페이지 : 10, 3페이지 : 20....)
//	size - 한페이지에서 표시할 게시글 수
	List<BoardDTO> selectAll(@Param("keyword") String keyword,
							 @Param("offset") int offest,
							 @Param("size") int size);
	
//	전체 게시글 수 => 페이징, 검색 결과 수 계산에 사용
	int selectCount(@Param("keyword") String keyword);
	
//	게시글 상세 조회
	BoardDTO selectById(@Param("boardId") int boardId);
	
//	조회수 증가 -> 상세보기 화면을 열 때 호출
	void updateHit(@Param("boardId") int boardId);
	
//	게시글 추가
	void insertBoard(BoardDTO boardDTO);
	
//	게시글 수정 : 제목, 내용 수정
	void updateBoard(BoardDTO boardDTO);
	
//	게시글 삭제 : 게시글 번호에 해당하는 행 삭제
	void deleteBoard(@Param("boardId") int boardId);
	
//	최신글
	List<BoardDTO> selectNew(@Param("limit") int limit);
	
//	인기글
	List<BoardDTO> selectPopular(@Param("limit") int limit);
	
//	내가 쓴 게시글 (마이페이지)
	List<BoardDTO> selectByMemberId(@Param("memberId") int memberId);
	
//	내가 쓴 게시글 - 한 페이지 분량 (마이페이지 페이징)
	List<BoardDTO> selectMyBoardPage(@Param("memberId") int memberId,
									 @Param("offset") int offset,
									 @Param("size") int size);
	
//	내가 쓴 게시글 전체 개수
	int selectMyBoardCount(@Param("memberId") int memberId);
	
}