package com.example.semiproject.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ScoreDTO {
	
	private int scoreId;	
    private String gameType;    // 'number', 'reaction', 'tetris'
    private Integer score;        // 브라우저에서 안 보내면 null → 서버에서 검사
    private String scoreDate;    // 기록 날짜
    private int memberId;        // 세션에서 꺼내서 넣음
}
