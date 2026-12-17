const likeBtn = document.getElementById('likeBtn');
const likeIcon = document.getElementById('likeIcon');
const likeCountEl = document.getElementById('likeCount');
const metaLikeCountEl = document.getElementById('metaLikeCount');
const likeMsg = document.getElementById('likeMsg');

// 버튼 모양, 숫자 변경
function renderLike(like, likeCount) {
	likeBtn.classList.toggle('liked', like);
	likeIcon.textContent = like ? '♥' : '♡';
	likeCountEl.textContent = likeCount;
	if (metaLikeCountEl) metaLikeCountEl.textContent = likeCount;
}

likeBtn.addEventListener('click', function() {
	if(likeBtn.dataset.login !== 'true')
		{
			likeMsg.innerHTML = '<a href="/member/login">로그인</a> 후 좋아요를 누를 수 있어요.';
			return;
		}
		const boardId = likeBtn.dataset.boardId;
		likeBtn.disabled = true;
		
		fetch('/board/like/' + boardId, {method: 'POST'})
			  .then(response => response.json())
			  .then(data => {
				  if (data.success)
				  {
					renderLike(data.liked, data.likeCount);
					likeMsg.textContent = '';
				  }
				  else
				  {
						likeMsg.textContent = data.message;
				 　}
			  })
			  .catch(() => {
			      likeMsg.textContent = '서버와 통신할 수 없습니다.';
			  })
			  .finally(() => {
			      likeBtn.disabled = false;
			  });
})