package com.example.semiproject.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
	
// 아무 경로 없이 서버 주소만 입력했을 때 ex : localhost:8100
	@GetMapping("/")
	public String home() {
		return "redirect:/main";
	}
}
