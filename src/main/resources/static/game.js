// 게임 상태 관리
class OthelloGame {
    constructor() {
        this.stompClient = null;
        this.connected = false;
        this.playerId = null;
        this.playerName = null;
        this.playerColor = null;
        this.currentRoomId = null;
        this.opponentName = null;
        this.myTurn = false;
        this.board = this.initializeBoard();
        this.validMoves = [];
        
        this.initializeUI();
        this.bindEvents();
    }
    
    initializeBoard() {
        // 8x8 빈 보드 생성
        const board = Array(8).fill().map(() => Array(8).fill(0));
        // 초기 위치에 돌 배치
        board[3][3] = 2; // White
        board[3][4] = 1; // Black
        board[4][3] = 1; // Black
        board[4][4] = 2; // White
        return board;
    }
    
    initializeUI() {
        this.createBoard();
        this.updateBoard();
        this.updateScore();
        this.updateConnectionStatus('연결되지 않음');
    }
    
    createBoard() {
        const boardElement = document.getElementById('gameBoard');
        boardElement.innerHTML = '';
        
        for (let row = 0; row < 8; row++) {
            for (let col = 0; col < 8; col++) {
                const cell = document.createElement('div');
                cell.className = 'cell';
                cell.dataset.row = row;
                cell.dataset.col = col;
                cell.addEventListener('click', (e) => this.handleCellClick(e));
                boardElement.appendChild(cell);
            }
        }
    }
    
    updateBoard() {
        const cells = document.querySelectorAll('.cell');
        cells.forEach((cell, index) => {
            const row = Math.floor(index / 8);
            const col = index % 8;
            const piece = this.board[row][col];
            
            // 기존 돌 제거
            cell.innerHTML = '';
            cell.classList.remove('valid-move', 'last-move');
            
            // 돌이 있으면 표시
            if (piece !== 0) {
                const pieceElement = document.createElement('div');
                pieceElement.className = `piece ${piece === 1 ? 'black' : 'white'}`;
                cell.appendChild(pieceElement);
            }
        });
        
        // 유효한 수 표시
        if (this.myTurn && this.validMoves) {
            this.validMoves.forEach(move => {
                const cell = document.querySelector(`[data-row="${move.row}"][data-col="${move.col}"]`);
                if (cell) {
                    cell.classList.add('valid-move');
                }
            });
        }
    }
    
    updateScore() {
        let blackCount = 0;
        let whiteCount = 0;
        
        for (let row = 0; row < 8; row++) {
            for (let col = 0; col < 8; col++) {
                if (this.board[row][col] === 1) blackCount++;
                else if (this.board[row][col] === 2) whiteCount++;
            }
        }
        
        document.getElementById('blackScore').textContent = blackCount;
        document.getElementById('whiteScore').textContent = whiteCount;
    }
    
    updateConnectionStatus(status) {
        document.getElementById('connectionStatus').textContent = status;
    }
    
    updateGameInfo() {
        const currentPlayerInfo = document.getElementById('currentPlayerInfo');
        const myColorInfo = document.getElementById('myColorInfo');
        const opponentInfo = document.getElementById('opponentInfo');
        const turnInfo = document.getElementById('turnInfo');
        
        if (this.playerColor) {
            myColorInfo.textContent = this.playerColor === 1 ? '흑돌' : '백돌';
        } else {
            myColorInfo.textContent = '-';
        }
        
        if (this.opponentName) {
            opponentInfo.textContent = this.opponentName;
        } else {
            opponentInfo.textContent = '-';
        }
        
        if (this.myTurn) {
            turnInfo.textContent = '당신의 차례입니다!';
            turnInfo.className = 'turn-info my-turn';
            currentPlayerInfo.textContent = '나';
        } else if (this.currentRoomId) {
            turnInfo.textContent = '상대방 차례...';
            turnInfo.className = 'turn-info';
            currentPlayerInfo.textContent = this.opponentName || '상대방';
        } else {
            turnInfo.textContent = '게임 대기 중...';
            turnInfo.className = 'turn-info';
            currentPlayerInfo.textContent = '-';
        }
    }
    
    bindEvents() {
        // 연결 버튼
        document.getElementById('connectBtn').addEventListener('click', () => {
            if (this.connected) {
                this.disconnect();
            } else {
                this.connect();
            }
        });
        
        // 새 게임 버튼
        document.getElementById('newGameBtn').addEventListener('click', () => this.startNewGame());
        
        // 엔터 키 이벤트
        document.getElementById('playerName').addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.connect();
        });
    }
    
    connect() {
        const playerName = document.getElementById('playerName').value.trim();
        const serverUrl = document.getElementById('serverUrl').value.trim();
        
        if (!playerName) {
            alert('이름을 입력하세요!');
            return;
        }
        
        this.playerName = playerName;
        
        try {
            const socket = new SockJS(`http://${serverUrl}/othello-websocket`);
            this.stompClient = Stomp.over(socket);
            
            this.stompClient.connect({}, 
                (frame) => this.onConnected(frame),
                (error) => this.onError(error)
            );
            
            this.updateConnectionStatus('연결 중...');
            this.addLog('서버에 연결 중...');
        } catch (error) {
            this.addLog(`연결 오류: ${error.message}`, true);
            this.updateConnectionStatus('연결 실패');
        }
    }
    
    onConnected(frame) {
        this.connected = true;
        this.updateConnectionStatus(`연결됨: ${document.getElementById('serverUrl').value}`);
        this.addLog('서버에 연결되었습니다!');
        
        // UI 업데이트
        document.getElementById('connectBtn').textContent = '연결 끊기';
        document.getElementById('playerName').disabled = true;
        document.getElementById('serverUrl').disabled = true;
        
        // 구독 설정
        this.stompClient.subscribe('/user/topic/connected', (message) => this.onPlayerConnected(message));
        this.stompClient.subscribe('/topic/game-events', (message) => this.onGameEvent(message));
        this.stompClient.subscribe('/user/topic/error', (message) => this.onError(message));
        
        // 플레이어 연결 요청
        this.stompClient.send('/app/connect', {}, JSON.stringify({
            name: this.playerName
        }));
    }
    
    onPlayerConnected(message) {
        const data = JSON.parse(message.body);
        
        if (data.status === 'rejected') {
            // 접속 거부
            this.addLog(data.message, true);
            alert(data.message);
            this.disconnect();
            return;
        }
        
        this.playerId = data.playerId;
        this.addLog(`${data.playerName}으로 로그인했습니다.`);
        
        if (data.waiting === true) {
            this.addLog(data.message);
            document.getElementById('waitingStatus').innerHTML = `<p>${data.message}</p>`;
        } else if (data.waiting === false) {
            this.addLog(data.message);
            document.getElementById('waitingStatus').innerHTML = `<p>${data.message}</p>`;
        }
    }
    
    disconnect() {
        if (this.stompClient) {
            this.stompClient.disconnect();
        }
        
        this.connected = false;
        this.playerId = null;
        this.currentRoomId = null;
        this.opponentName = null;
        this.myTurn = false;
        this.playerColor = null;
        
        this.updateConnectionStatus('연결되지 않음');
        this.addLog('서버 연결이 해제되었습니다.');
        
        // UI 초기화
        document.getElementById('connectBtn').textContent = '연결';
        document.getElementById('playerName').disabled = false;
        document.getElementById('serverUrl').disabled = false;
        document.getElementById('waitingStatus').innerHTML = '<p>연결 후 자동으로 매칭됩니다</p>';
        
        this.updateGameInfo();
        
        // 보드 초기화
        this.board = this.initializeBoard();
        this.updateBoard();
        this.updateScore();
    }
    
    onError(error) {
        console.error('WebSocket error:', error);
        this.addLog(`오류: ${error.message || error}`, true);
        
        if (!this.connected) {
            this.updateConnectionStatus('연결 실패');
        }
    }
    
    
    onGameEvent(message) {
        console.log('onGameEvent 호출됨:', message.body);
        const data = JSON.parse(message.body);
        
        if (data.type === 'GAME_START') {
            this.handleBroadcastGameStart(data);
        } else if (data.type === 'GAME_UPDATE') {
            this.handleGameUpdate(data);
        } else if (data.type === 'OPPONENT_DISCONNECTED') {
            this.handleOpponentDisconnected(data);
        }
    }
    
    handleBroadcastGameStart(data) {
        console.log('브로드캐스트 게임 시작:', data);
        
        // 내가 이 게임의 플레이어인지 확인
        if (data.player1Id === this.playerId) {
            this.playerColor = 1; // BLACK
            this.opponentName = data.player2Name;
        } else if (data.player2Id === this.playerId) {
            this.playerColor = 2; // WHITE
            this.opponentName = data.player1Name;
        } else {
            console.log('내 게임이 아님');
            return;
        }
        
        this.currentRoomId = data.roomId;
        this.board = data.board;
        this.myTurn = (data.currentPlayer === this.playerColor);
        this.validMoves = data.validMoves || [];
        
        console.log('=== 게임 시작 완료 ===');
        console.log('내 ID:', this.playerId);
        console.log('내 색상:', this.playerColor);
        console.log('내 차례:', this.myTurn);
        console.log('상대방:', this.opponentName);
        
        this.updateBoard();
        this.updateScore();
        this.updateGameInfo();
        
        this.addLog(`게임이 시작되었습니다! 상대방: ${this.opponentName}`);
        this.addLog(`당신은 ${this.playerColor === 1 ? '흑돌' : '백돌'}입니다.`);
        
        // 대기 상태 업데이트
        document.getElementById('waitingStatus').innerHTML = '<p>게임 진행 중!</p>';
    }
    
    handleCellClick(event) {
        if (!this.myTurn || !this.connected || !this.currentRoomId) {
            return;
        }
        
        const row = parseInt(event.target.dataset.row);
        const col = parseInt(event.target.dataset.col);
        
        // 유효한 수인지 확인
        const isValidMove = this.validMoves.some(move => move.row === row && move.col === col);
        if (!isValidMove) {
            return;
        }
        
        // 서버로 이동 전송
        this.stompClient.send('/app/game/move', {}, JSON.stringify({
            row: row,
            col: col
        }));
        
        this.addLog(`수를 두었습니다: ${String.fromCharCode(65 + col)}${row + 1}`);
        this.myTurn = false;
        this.updateGameInfo();
    }
    
    handleGameUpdate(data) {
        // 내 게임인지 확인
        if (data.roomId !== this.currentRoomId) {
            return;
        }
        
        console.log('게임 업데이트:', data);
        
        this.board = data.board;
        this.myTurn = (data.currentPlayer === this.playerColor);
        this.validMoves = data.validMoves || [];
        
        if (data.lastMove) {
            const { row, col } = data.lastMove;
            const cell = document.querySelector(`[data-row="${row}"][data-col="${col}"]`);
            if (cell) {
                cell.classList.add('last-move');
            }
        }
        
        this.updateBoard();
        this.updateScore();
        this.updateGameInfo();
        
        if (data.gameOver) {
            this.handleGameOver(data);
        }
    }
    
    
    handleGameOver(data) {
        this.myTurn = false;
        this.updateGameInfo();
        
        let resultText = '';
        if (data.winner === 'DRAW') {
            resultText = '무승부입니다!';
        } else {
            const winner = data.winner === 'BLACK' ? '흑돌' : '백돌';
            const isMyWin = (data.winner === 'BLACK' && this.playerColor === 1) || 
                           (data.winner === 'WHITE' && this.playerColor === 2);
            resultText = isMyWin ? `축하합니다! ${winner} 승리!` : `${winner} 승리!`;
        }
        
        document.getElementById('gameResult').textContent = resultText;
        document.getElementById('gameOverModal').style.display = 'block';
        
        this.addLog(`게임 종료: ${resultText}`, true);
        this.currentRoomId = null;
    }
    
    handleOpponentDisconnected(data) {
        console.log('상대방 연결 해제:', data);
        
        // 내 게임인지 확인
        if (this.currentRoomId && (data.roomId === this.currentRoomId || !data.roomId)) {
            this.addLog(data.message, true);
            
            // 강제 연결 해제
            if (data.forceDisconnect) {
                alert(data.message);
                this.disconnect(); // 완전히 연결 해제
                console.log('강제 연결 해제 완료');
            }
        }
    }
    
    
    startNewGame() {
        document.getElementById('gameOverModal').style.display = 'none';
        
        // 보드 초기화
        this.board = this.initializeBoard();
        this.updateBoard();
        this.updateScore();
        this.updateGameInfo();
        
        this.addLog('새 게임을 시작할 수 있습니다.');
        this.addLog('다시 연결하면 새로운 게임을 시작할 수 있습니다.');
    }
    
    
    addLog(message, isImportant = false) {
        const logElement = document.getElementById('gameLog');
        const entry = document.createElement('p');
        entry.className = isImportant ? 'log-entry important' : 'log-entry';
        entry.textContent = `[${new Date().toLocaleTimeString()}] ${message}`;
        
        logElement.appendChild(entry);
        logElement.scrollTop = logElement.scrollHeight;
        
        // 로그 개수 제한 (최대 50개)
        while (logElement.children.length > 50) {
            logElement.removeChild(logElement.firstChild);
        }
    }
}

// 게임 초기화
document.addEventListener('DOMContentLoaded', () => {
    window.othelloGame = new OthelloGame();
});

// 모달 외부 클릭 시 닫기
window.addEventListener('click', (event) => {
    const gameOverModal = document.getElementById('gameOverModal');
    
    if (event.target === gameOverModal) {
        document.getElementById('gameOverModal').style.display = 'none';
    }
});