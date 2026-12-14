package com.example.semiproject.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.semiproject.dto.RankDTO;
import com.example.semiproject.dto.ScoreDTO;
import com.example.semiproject.mapper.GameMapper;

@Service
public class GameService {

	@Autowired
	private GameMapper gameMapper;

//	있는 게임인지 확인 (주소를 직접 입력해서 없는 게임으로 들어오는 것 방지)
	public boolean isValidGame(String gameType) {
		return "number".equals(gameType)
			|| "reaction".equals(gameType)
			|| "tetris".equals(gameType)
			|| "runner".equals(gameType);
	}

//	낮은 점수가 좋은 게임인지 확인
//	숫자 맞추기(시도 횟수), 반응속도(ms) → 낮을수록 좋음 → true
//	테트리스(점수), 점프 러너(거리 m)       → 높을수록 좋음 → false
	public boolean isLowerBetter(String gameType) {
		return !"tetris".equals(gameType) && !"runner".equals(gameType);
	}

//	점수가 허용 범위 안인지 확인 (말도 안 되는 점수 저장 방지)
	public boolean isValidScore(String gameType, Integer score) {
		if (score == null) return false;
		if ("number".equals(gameType))   return score >= 1 && score <= 100;
		if ("reaction".equals(gameType)) return score >= 50 && score <= 5000;
		if ("tetris".equals(gameType))   return score >= 0 && score <= 9999999;
		if ("runner".equals(gameType))   return score >= 0 && score <= 999999;
		return false;
	}

//	게임 이름 (화면 표시용)
	public String getGameName(String gameType) {
		if ("number".equals(gameType))   return "숫자 맞추기";
		if ("reaction".equals(gameType)) return "반응속도 테스트";
		if ("runner".equals(gameType))   return "점프 러너";
		return "테트리스";
	}

//	점수 단위 (화면 표시용)
	public String getUnit(String gameType) {
		if ("number".equals(gameType))   return "회";
		if ("reaction".equals(gameType)) return "ms";
		if ("runner".equals(gameType))   return "m";
		return "점";
	}

//	점수 저장
	public void saveScore(ScoreDTO scoreDTO) {
		gameMapper.insertScore(scoreDTO);
	}
//  게임 목록 (랭킹 화면 탭용) : 키 = 게임 코드, 값 = 게임 이름
//  LinkedHashMap : 넣은 순서대로 꺼내지므로 탭 순서가 항상 같음
  public Map<String, String> getGames() {
      Map<String, String> games = new LinkedHashMap<>();
      games.put("number", getGameName("number"));
      games.put("reaction", getGameName("reaction"));
      games.put("tetris", getGameName("tetris"));
      games.put("runner", getGameName("runner"));
      return games;
  }

//  게임별 랭킹 상위 limit명 (메인 화면용)
  public List<RankDTO> getRank(String gameType, int limit) {
      return gameMapper.selectRank(gameType, isLowerBetter(gameType), 0, limit);
  }

//  게임별 랭킹 한 페이지 (랭킹 화면용)
  public List<RankDTO> getRankPage(String gameType, int offset, int size) {
      return gameMapper.selectRank(gameType, isLowerBetter(gameType), offset, size);
  }

//  랭킹에 오른 회원 수 (페이지 수 계산용)
  public int getRankCount(String gameType) {
      return gameMapper.selectRankCount(gameType);
  }

//  내 게임 기록 : 게임별 최고 기록 + 내 순위 (메인, 마이페이지용)
  public List<RankDTO> getMyRecords(int memberId) {
      return gameMapper.selectMyRecords(memberId);
  }
//	내 최고 기록 (기록이 없으면 null)
	public Integer getMyBest(String gameType, int memberId) {
		return gameMapper.selectMyBest(gameType, isLowerBetter(gameType), memberId);
	}
}