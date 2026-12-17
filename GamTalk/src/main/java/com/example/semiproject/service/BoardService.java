package com.example.semiproject.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.semiproject.dto.BoardDTO;
import com.example.semiproject.mapper.BoardMapper;

@Service
public class BoardService {

	@Autowired
	private BoardMapper boardMapper;
	
// 게시글 목록
//	- keyword가 빈 문자열이면 전체 목록, 내용이 있으면 검색 결과 반환
	public List<BoardDTO> getBoardList(String keyword, int offset, int size){
		return boardMapper.selectAll(keyword, offset, size);
	}
	
//	전체 또는 검색 결과 게시글 수
	public int getBoardCount(String keyword) {
		return boardMapper.selectCount(keyword);
	}

//	상세 조회 : 게시글 번호로 1개 조회
	public BoardDTO getBoardById(int boardId) {
		return boardMapper.selectById(boardId);
	}

// 조회수 증가
	public void incrementHit(int boardId) 
	{
		boardMapper.updateHit(boardId);
	}
	
//	게시글 등록 
	public void insertBoard(BoardDTO boardDTO) {
		boardMapper.insertBoard(boardDTO);
	}
	
//	게시글 수정
	public void updateBoard(BoardDTO boardDTO) {
		boardMapper.updateBoard(boardDTO);
	}
	
	public void deleteBoard(int boardId) {
		boardMapper.deleteBoard(boardId);
	}
	
//	최신글 limit개
	public List<BoardDTO> getNewList(int limit){
		return boardMapper.selectNew(limit);
	}
 	
//	인기글 limit개
	public List<BoardDTO> getPopularList(int limit){
		return boardMapper.selectPopular(limit);
	}

//	내가 쓴 게시글 (전체 - 페이지 없이)
	public List<BoardDTO> getMyBoard(int memberId){
		return boardMapper.selectByMemberId(memberId);
	}
	
//	내가 쓴 게시글 (마이페이지 - 한 페이지 분량만)
//	offset : 건너뛸 개수 (1페이지 0, 2페이지 10 ...)
//	size   : 가져올 개수 (10)
	public List<BoardDTO> getMyBoardPage(int memberId, int offset, int size){
		return boardMapper.selectMyBoardPage(memberId, offset, size);
	}
	
//	내가 쓴 게시글 전체 개수 (전체 페이지 수 계산용)
	public int getMyBoardCount(int memberId) {
		return boardMapper.selectMyBoardCount(memberId);
	}
	
}