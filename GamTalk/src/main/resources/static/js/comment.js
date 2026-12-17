// 댓글 처리 AJAX

// 댓글 수 표시 업데이터
// delta : + 1
function updateCommentCount(delta){
	const countEl = document.getElementById("commentCount");
	// parseInt() - 화면의 텍스트 "3"을 숫자 3으로 변환(산술 연산을 위해)
	countEl.textContent = parseInt(countEl.textContent) + delta;// value 는 입력요소 지금은 span이니 textContent
}

// HTML 특수문자를 화면에 글자 그대로 보이도록 바꿈 (XSS 방지)
// 예) <b>안녕</b> 을 입력하면 굵은 글씨가 아니라 "<b>안녕</b>" 글자 그대로 표시
function escapeHtml(text){
    return String(text)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

// 새 댓글 DOM요소를 댓글 목록에 추가
// comment - 서버가 JSON으로 응답한 댓글 데이터(commentDTO 필드와 동일)
function appendComment(comment){
	// 현재 로그인 사용자 ID 를 hidden input 에서 읽어옴
	//<input type="hidden" id="loginMemberId" th:value="${loginMemberId}">
	const loginMemberId = parseInt(document.getElementById("loginMemberId").value)
	
	
	// 1) 새 div 태그 하나 생성
	const div = document.createElement('div');
	div.className = "comment-item";
	div.id = 'comment-'+comment.commentId; // id로 나중에 찾아 삭제하기 위해

	// 2) 본인 댓글이면 삭제 버튼 HTML 추가
	// comment.memberId 와 loginMemberId 비교
	const deleteBtn = (comment.memberId === loginMemberId)
	? `<button class="btn btn-sm btn-danger" onclick="deleteComment(${comment.commentId})">삭제</button>`
	: '';

	// 3) 위에 만든 div요소에 span요소들과 삭제 버튼 넣기
	div.innerHTML =
	`<span class="comment-author">`+ escapeHtml(comment.memberLoginId) + `</span>` + 
	`<span class="comment-content">`+ escapeHtml(comment.commentContent) + `</span>` + 
	`<span class="comment-date">`+ escapeHtml(comment.commentDate) + `</span>` +
	deleteBtn;

	// 4) 지금까지 만든 div요소를 댓글 목록에 추가 => 화면에 나타남
	document.getElementById('commentList').appendChild(div);
	
	
	
}

// 댓글 등록 (Ajax) - 댓글 등록버튼을 누르면 실행
// async : 이 함수안에서 await를 사용하겠다고 선언
async function submitComment(){
   
   // hidden input에서 게시글 번호와 댓글 내용 요소 가져오기
   const boardId = document.getElementById('boardId').value;
   const contentInput = document.getElementById('commentContent');
   const content = contentInput.value.trim(); // trim() - 앞뒤 공백 제거
   
   // console.log('boardId : ' + boardId);
   // console.log('content : ' + content);
   
   // 댓글에 아무 내용이 없는 경우 -> 함수 종료
   if(!content){
      alert("댓글에 내용을 입력해주세요.");
      return; // 함수 종료
   }
   
   // POST /comment/insert 요청
   try{
      const response = await fetch('/comment/insert', {
         method : 'POST',  // 전송 방식
         headers : {'Content-Type' : 'application/json'},
         // headers.Content-Type -> 내가 보내는 데이터의 형식을 서버에 알림  
         // 'application/json' -> 본문이 JSON 형식임으로 명시(필수)
         body:JSON.stringify({
            boardId : parseInt(boardId),  // 숫자형으로 변환(문자열이면 DB에서 오류)
            commentContent : content
         })
      });
      
      const result = await response.json(); // 서버가 보낸 JSON문자열을 js객체로 변환
      // console.log(result);
      
	  // 추가에 성공했을때
	  if(result.success)
		{
			// 화면에 추가한 댓글 요소 넣기
			appendComment(result.comment);
			
			// 댓글 입력창 초기화(비우기)
			contentInput.value = '';
			
			// 댓글 개수 + 1
			updateCommentCount(1);
		}
	  else
		{
			// 추가 실패
			alert(result.message || '댓글 등록에 실패했습니다.');
		}
	  
   }catch(error){
      // 네트워크 오류 등 예외 상황 처리
      // try 영역 안의 코드가 오류가 발생하면 catch영역  실행
      alert('오류가 발생했습니다!!');
      console.log(error); // 오류 내용 확인
   }
   
}  

// 댓글 삭제(AJAX)

async function deleteComment(commentId){

	if(!confirm("댓글을 삭제하시겠습니까?"))
		{
			return; // 취소 버튼을 누르면 삭제 취소 => 함수 종료
		}
		
		try
		{
			const response = await fetch("/comment/delete/" + commentId, {
				method : "POST"
			});
			
			const result = await response.json() // json을 js객체로 변환

			if(result.success){
				// 삭제 성공 시
				// 해당 댓글 화면에서 바로 삭제
				
				// id="comment-{commentId}"로 설정된 DOM 요소를 찾아 삭제
				document.getElementById('comment-' + commentId).remove();
				updateCommentCount(-1); // 댓글 수 -1
			}
			else
			{
				 alert(result.message || "댓글 삭제 실패");   	
			}
						
		}
		catch(error)
		{
			alert("오류 발생~!!");
			console.log(error)
		}

}
