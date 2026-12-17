/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 교인·교구·부서 대상 알림톡·SMS 발송 (교회 ERP)  COM-01  REQ-COM-F-001/004
 * ① 대상 추출(제외 규칙 적용) → ② 메시지(치환·예약·테스트) → ③ 발송 이력
 * 발송 = CHM_MSG_SEND/DTL 적재 + SEND_ST '10' 대기. 알림톡 API 연동은 서버 TODO.
 * 외부 화면(교인조회·수신동의·작정 등)에서 custCdList 파라미터로 열리면 그 목록을 대상으로 한정.
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('MsgSendRegController', MsgSendRegController);

	MsgSendRegController.$inject = ['HttpService'];

	function MsgSendRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData     = null;
		vm.flexTarget   = null;   // 대상 미리보기
		vm.flexHist     = null;   // 발송 이력
		vm.flexHistDtl  = null;   // 이력 상세
		vm.summary      = {};
		vm.msg          = {};
		vm.hist         = {};
		vm.deptComboData = null;
		//-------------------------------------------------------
		vm.initCond        = initCond;
		vm.query           = extractTarget;  // 표준 [조회] = 대상 추출
		vm.extractTarget   = extractTarget;
		vm.send            = send;
		vm.sendTest        = sendTest;
		vm.queryHistory    = queryHistory;
		vm.insertVar       = insertVar;
		vm.clearCustCdList = clearCustCdList;
		vm.setOpenWithCondData = setOpenWithCondData;  // url 이동 후 대상 한정

		vm.flexHistInitialized = function (sender) {
			sender.selectionChanged.addHandler(function (s) {
				var item = s.collectionView ? s.collectionView.currentItem : null;
				if (!item || !item.sendSeq) { vm.flexHistDtl.setData([]); return; }
				vm.flexHistDtl.query('/chm/msgSendReg/queryHistoryDtl', { sendSeq: item.sendSeq }).then(function (response) {
					vm.flexHistDtl.setData(response.data || []);
				});
			});
		};

		function initCond() {
			vm.condData = {
				parishCd: '', chmDeptCd: '', positionCd: '', memberSt: '',
				absentWeeks: '', ageFr: '', ageTo: '',
				excludeDropYn: '1', adYn: '0',
				custCdList: []
			};
			vm.summary = { totalCnt: 0, targetCnt: 0, refuseCnt: 0, noMobileCnt: 0, noAdCnt: 0 };
			vm.msg = { channelTp: '30', templateCd: '', templateNm: '', senderNo: '', reserveDt: null, reserveTime: '', adYn: '0', msgTxt: '', testMobilNo: '' };
			vm.hist = { histFrDt: vmerp.getDateCalc ? vmerp.getDateCalc(-90) : null, histToDt: vmerp.getDate() };
			if (!vm.deptComboData) loadDepts();
		}

		function loadDepts() {
			HttpService('/chm/msgSendReg/queryDepts', {}).then(function (response) {
				vm.deptComboData = response.data || [];
			});
		}

		//① 대상 추출
		function extractTarget() {
			var cond = angular.copy(vm.condData);
			if (!vmerp.isEmpty(cond.ageFr) && !vmerp.isEmpty(cond.ageTo) && parseInt(cond.ageFr, 10) > parseInt(cond.ageTo, 10)) {
				alert('연령 범위를 확인하세요.'); return;
			}
			return HttpService('/chm/msgSendReg/extractTarget', cond).then(function (response) {
				var data = response.data || {};
				vm.summary = data.summary || {};
				vm.flexTarget.setData(data.list || []);
				return data;
			});
		}

		//② 발송
		function send() {
			var targets = vm.flexTarget.collectionView ? vm.flexTarget.collectionView.sourceCollection : [];
			if (!targets || !targets.length) { alert('대상을 먼저 추출하세요.'); return; }
			if (!validateMsg()) return;
			if (!(vm.summary.targetCnt > 0)) { alert('발송 가능한 대상이 없습니다. (제외 사유를 확인하세요)'); return; }
			var when = vmerp.isEmpty(vm.msg.reserveDt) ? '즉시' : (fmtDate(vm.msg.reserveDt) + ' ' + (vm.msg.reserveTime || '00:00') + ' 예약');
			if (!confirm(vm.summary.targetCnt + '명에게 ' + when + ' 발송하시겠습니까?')) return;

			var saveData = buildSaveData('0');
			saveData.targets = targets;
			HttpService('/chm/msgSendReg/send', saveData).then(function (response) {
				var r = response.data || {};
				alert('발송 등록 완료 (No.' + r.sendSeq + ', 대상 ' + r.targetCnt + '명). 발송 상태는 이력에서 확인하세요.');
				queryHistory();
			});
		}

		//② 테스트 발송 : 입력한 번호 1건
		function sendTest() {
			if (!validateMsg()) return;
			if (vmerp.isEmpty(vm.msg.testMobilNo)) { alert('테스트 발송 휴대폰 번호를 입력하세요.'); return; }
			if (!confirm(vm.msg.testMobilNo + ' 로 테스트 발송하시겠습니까?')) return;
			var saveData = buildSaveData('1');
			HttpService('/chm/msgSendReg/send', saveData).then(function (response) {
				alert('테스트 발송 등록 완료 (No.' + (response.data || {}).sendSeq + ')');
				queryHistory();
			});
		}

		function validateMsg() {
			if (vmerp.isEmpty(vm.msg.channelTp)) { alert('채널을 선택하세요.'); return false; }
			if (vmerp.isEmpty(vm.msg.msgTxt)) { alert('메시지 내용을 입력하세요.'); return false; }
			if (!vmerp.isEmpty(vm.msg.reserveTime) && !/^\d{2}:\d{2}$/.test(vm.msg.reserveTime)) { alert('예약 시간은 HH:MM 형식으로 입력하세요.'); return false; }
			if (vm.msg.adYn == '1') {
				var h = vmerp.isEmpty(vm.msg.reserveTime) ? new Date().getHours() : parseInt(vm.msg.reserveTime.substring(0, 2), 10);
				if (vmerp.isEmpty(vm.msg.reserveDt) || !vmerp.isEmpty(vm.msg.reserveTime)) {
					if (h >= 21 || h < 8) { alert('광고성 메시지는 21시~08시에 발송(예약)할 수 없습니다.'); return false; }
				}
			}
			return true;
		}

		function buildSaveData(testYn) {
			var reserve = null;
			if (!vmerp.isEmpty(vm.msg.reserveDt)) {
				reserve = fmtDate(vm.msg.reserveDt) + ' ' + (vmerp.isEmpty(vm.msg.reserveTime) ? '09:00' : vm.msg.reserveTime);
			}
			return {
				channelTp: vm.msg.channelTp,
				templateCd: vm.msg.templateCd,
				templateNm: vm.msg.templateNm,
				senderNo: vm.msg.senderNo,
				reserveDatetime: reserve,
				msgTxt: vm.msg.msgTxt,
				adYn: vm.msg.adYn,
				testYn: testYn,
				testMobilNo: vm.msg.testMobilNo,
				cond: angular.copy(vm.condData)
			};
		}

		//③ 발송 이력
		function queryHistory() {
			var cond = { histFrDt: vm.hist.histFrDt, histToDt: vm.hist.histToDt };
			vm.flexHist.query('/chm/msgSendReg/queryHistory', cond).then(function (response) {
				vm.flexHist.setData(response.data || []);
				vm.flexHistDtl.setData([]);
			});
		}

		//치환 변수 삽입
		function insertVar(v) {
			vm.msg.msgTxt = (vm.msg.msgTxt || '') + v;
		}

		//외부 화면 전달 교인 목록 해제
		function clearCustCdList() {
			vm.condData.custCdList = [];
		}

		//url로 메뉴이동 후 실행 : {custCdList: [...]} 또는 {parishCd:..., ...}
		function setOpenWithCondData(param) {
			if (!param) return;
			if (param.custCdList && angular.isArray(param.custCdList)) {
				vm.condData.custCdList = param.custCdList.slice(0);
			}
			if (param.adYn) { vm.condData.adYn = param.adYn; vm.msg.adYn = param.adYn; }
			if (param.msgTxt) vm.msg.msgTxt = param.msgTxt;
			if (param.templateNm) vm.msg.templateNm = param.templateNm;
			['parishCd', 'chmDeptCd', 'positionCd', 'memberSt', 'absentWeeks'].forEach(function (k) {
				if (param[k] !== undefined) vm.condData[k] = param[k];
			});
			extractTarget();
		}

		//Date|string → yyyy-MM-dd
		function fmtDate(d) {
			if (!d) return '';
			if (angular.isString(d)) {
				var s = d.replace(/[^0-9]/g, '');
				return s.length >= 8 ? s.substr(0, 4) + '-' + s.substr(4, 2) + '-' + s.substr(6, 2) : d;
			}
			var m = d.getMonth() + 1, day = d.getDate();
			return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
		}
	}
})();
