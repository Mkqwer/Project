package com.example.semiproject.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.semiproject.dto.MemberDTO;
import com.example.semiproject.service.MemberService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/member")
public class MemberController {

	@Autowired
	private MemberService memberService;
	
//	회원가입 폼으로 이동
	@GetMapping("/join")
	public String joinForm() {
		return "member/join";
	}
	
//	회원가입 처리 POST /member/join
	@PostMapping("/join")
	public String join(MemberDTO memberDTO, RedirectAttributes redirectAttributes) {
//		아이디 중복확인 - DB에 이미 같은 아이디가 있으면 가입 불가
//		FlashAttribute() => 세션에 데이터를 잠깐 저장 다음 요청에서 꺼내 쓰자마자
//			자동으로 삭제됨
//			=> 새로고침하면 에러가 사라짐				
		
		if(memberService.isLoginDuplicated(memberDTO.getMemberLoginId())) {
			redirectAttributes.addFlashAttribute("errorMsg", "이미 사용 중인 아이디입니다. 다른아이디를 입력해주세요");
			return "redirect:/member/join";
		}
		
		memberService.join(memberDTO);
		return "redirect:/member/login"; // 가입 완료 후 로그인 페이지로 이동
	}
	
//	로그인 폼으로 이동 GET /member/login
	@GetMapping("/login")
	public String loginForm() {
		return "member/login";
	}
	
//	로그인 처리 POST /member/login
//	@RequestParam("loginId") -> 폼 input의 name 속성값으로 파라미터를 받음
//	login.html의 name= "loginId"와 반드시 일치해야함
//	<input name="loginId"> -> @RequestParam("loginId") String loginId로
//	전달도미
	
//	세션 - 브라우저가 닫힐 때까지, 서버가 기억하고 있어야할 정보를 저장
	@PostMapping("/login")
	public String login(@RequestParam("loginId") String loginId,
						@RequestParam("pwd") String pwd,
						HttpSession session,
						RedirectAttributes redirectAttributes) {
//		DB에서 아이디 및 비밀번호 일치 여부 확인
		MemberDTO loginMember = memberService.login(loginId, pwd);
		
//		만약, loginMember에 null이 들어간 경우 -> 로그인 실패
		if(loginMember == null)
		{
//			에러 메시지를 가지고 로그인 페이지로 이동
			redirectAttributes.addFlashAttribute("error", "아이디 또는 비밀번호가 올바르지 않습니다");
			return "redirect:/member/login";
		}
		
//		로그인 성공 - 세션에 회원 정보를 저장
		session.setAttribute("loginMember", loginMember);
		return "redirect:/main";
	}
	
//	로그아웃 GET /member/logout
	@GetMapping("/logout")
	public String logout(HttpSession session) {
//		session.invalidate(); // 세션 전체를 무효화(로그인 회원 정보 포함)
		
//		로그인된 회원 정보만 삭제
//		=> setAttribute()로 지정한 key로 삭제
		session.removeAttribute("loginMember");
		return "redirect:/member/login";
	}
	
}
