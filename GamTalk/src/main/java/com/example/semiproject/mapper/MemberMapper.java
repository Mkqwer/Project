package com.example.semiproject.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.semiproject.dto.MemberDTO;

@Mapper
public interface MemberMapper {
	
//	회원 가입 : MEMBER 테이블에 데이터 추가
	void insertMember(MemberDTO memberDTO);
	
//	아이디 중복 확인 : 해당 아이디가 이미 있으면 1 반환, 없으면 0 반환
//	@Param("변수명") : XML에서 #{loginId}로 참조할 이름을 지정하는 어노테이션
//					 -> 매개변수에 전달할 값이 여러개일때 사용
//	위의 DTO객체는 1개일 때는 @Param없이 사용할 수 있음
//	단, int, String 등 기본 타입 파라미터는 1개여도 XML의 #{이름}과 일치시키려면
//		@Param을 붙이는 것이 안전한 방식
	int	countByLoginId(@Param("loginId")String loginId);
	
//	로그인 : 아이디와 비밀번호가 일치하는 회원 조회
//	-> 일치하는 회원이 없으면 null 반환
	MemberDTO selectByLoginIdAndPwd(@Param("loginId") String loginId,
									@Param("pwd") String pwd);
}
