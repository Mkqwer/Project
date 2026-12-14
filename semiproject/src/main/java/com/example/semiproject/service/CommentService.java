package com.example.semiproject.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.semiproject.dto.CommentDTO;
import com.example.semiproject.mapper.CommentMapper;



@Service
public class CommentService {
	
	@Autowired
	private CommentMapper commentMapper;
	
	public List<CommentDTO> getCommentsByBoardId(int boardId)
	{
		return commentMapper.selectByBoardId(boardId);
	}
	
//	댓글 등록 : DTO를 받아서 DB에 추가
	public void insertComment(CommentDTO commentDTO) {
		 commentMapper.insertComment(commentDTO);
	}
	
//	댓글 삭제 : 댓글 번호로 삭제
	public void deleteComment(int commentId) {
		commentMapper.deleteComment(commentId);
	}
	
//  댓글 1개 조회 (없으면 null)
  public CommentDTO getCommentById(int commentId) {
      return commentMapper.selectById(commentId);
  }
  
//  내가 쓴 댓글 (마이페이지용)
  public List<CommentDTO> getMyComments(int memberId) {
      return commentMapper.selectByMemberId(memberId);
  }
	
}
