package com.example.semiproject.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.semiproject.dto.RankDTO;
import com.example.semiproject.dto.ScoreDTO;

@Mapper
public interface GameMapper {

//	점수 저장 : MINIGAME_SCORE 테이블에 기록 추가
	void insertScore(ScoreDTO scoreDTO);

//	랭킹 조회 : 게임별로 회원당 최고 기록 1개씩, 상위 limit명
//	lowerIsBetter가 true면 낮은 점수가 1등, false면 높은 점수가 1등
	List<RankDTO> selectRank(@Param("gameType") String gameType,
							 @Param("lowerIsBetter") boolean lowerIsBetter,
                             @Param("offset") int offset,
                             @Param("size") int size);

//  랭킹에 오른 회원 수 (페이지 수 계산용)
	int selectRankCount(@Param("gameType") String gameType);
	
//	내 최고 기록 조회 : 기록이 없으면 null
	Integer selectMyBest(@Param("gameType") String gameType,
						 @Param("lowerIsBetter") boolean lowerIsBetter,
						 @Param("memberId") int memberId);

//  내 게임 기록 : 게임별 내 최고 기록 + 그 게임에서의 내 순위 (순위 높은 순)
  List<RankDTO> selectMyRecords(@Param("memberId") int memberId);


}