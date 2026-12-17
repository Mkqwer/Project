package com.example.semiproject.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

// Member테이블 1개의 행의 데이터를 담는 클래스
// @Data - 모든 필드의 getter, setter 메서드 자동 생성, toString() 오버라이딩
// @NoArgsConstructor - 생성자 자동 생성
@Data
@NoArgsConstructor
public class MemberDTO {
	
	private int memberId;
	private String memberLoginId;
	private String memberName;
	private String memberEmail;
	private String memberPwd;
	private String memberPhone;
}
