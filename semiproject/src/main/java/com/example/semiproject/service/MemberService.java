package com.example.semiproject.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.mapper.MemberMapper;

@Service
public class MemberService {
	@Autowired
	private MemberMapper memberMapper;
	
//	회원가입
//	cf) 서비스 메서드명은 SQL 쿼리문(insert)가 아닌 기능 의미로 지어주는 경우가 많음
	public void join(MemberDTO memberDTO) {
		memberMapper.insertMember(memberDTO);
	}
	
//	아이디 중복 확인
	public boolean isLoginDuplicated(String loginId) {
		return memberMapper.countByLoginId(loginId) > 0;
//		memberMapper가 반환하는 값이 1이상이면 true 아니면 false
	}
	
//	로그인 : 일치하는 회원이 있으면 MemberDTO 반환, 없으면 null
	public MemberDTO login(String loginId, String pwd) {
		return memberMapper.selectByLoginIdAndPwd(loginId, pwd);
	}
	
}
