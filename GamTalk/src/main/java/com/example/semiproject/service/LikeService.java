package com.example.semiproject.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.semiproject.dto.BoardDTO;
import com.example.semiproject.mapper.LikeMapper;

@Service
public class LikeService {
	
	@Autowired
	private LikeMapper likeMapper;
	
//	좋아요 토클
	public boolean toggleLike(int boardId, int memberId)
	{
		if (likeMapper.countMyLike(boardId, memberId) > 0)
		{
			likeMapper.deleteLike(boardId, memberId);
			return false;
		}
		likeMapper.insertLike(boardId, memberId);
		return true;
	}
	
//	내가 글에 좋아요 눌렀는지 여부
	public boolean isLiked(int boardId, int memberId)
	{
		return likeMapper.countMyLike(boardId, memberId) > 0;
	}
	
//	게시글의 좋아요 수
	public int getLikeCount(int boardId) {
		return likeMapper.countByBoardLike(boardId);
	}
	
//	마이페이지, 내가 좋아요 누른 글 목록
	public List<BoardDTO> getMyLikes(int memberId)
	{
		return likeMapper.selectMyLikes(memberId);
	}
}
