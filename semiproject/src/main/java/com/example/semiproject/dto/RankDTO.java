package com.example.semiproject.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RankDTO {
	
    private String memberLoginId;     // MEMBER 테이블과 JOIN해서 가져온 아이디
    private int score;                // 최고 기록
    private String scoreDate;         // 최근 플레이 날짜 (YYYY-MM-DD)
    
    private String gameType;           // 게임 종류 ('number', 'reaction', 'tetris')
    private int myRank;                // 그 게임에서 내 순위
	
}
