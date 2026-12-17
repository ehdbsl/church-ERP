/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 교인 조회·검색 (교회 ERP)  MBR-04  REQ-MBR-F-004/007
 * 원본 : fim/spns-mgm/sponsor-search (후원자조회) + 교구(하위 포함)·직분·상태·연령 조건, 더블클릭 → 교인 등록
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('MemberSearchController', MemberSearchController);

	MemberSearchController.$inject = ['HttpService', 'ContentsService'];

	function MemberSearchController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.summary  = {};
		//-------------------------------------------------------
		vm.initCond      = initCond;        // [초기화]
		vm.query         = query;           // [조회]
		vm.openMemberReg = openMemberReg;   // 교인 등록 바로가기
		vm.addMsgTarget  = addMsgTarget;    // 알림톡 대상 추가 (선택 교인 → 알림톡 발송 화면)
		vm.setOpenWithCondData = setOpenWithCondData;

		//그리드 기본설정
		vm.flexInitialized = function (sender, event) {
			//더블클릭 → 교인 등록 화면으로 이동 (sponsor-search 패턴)
			sender.vmDblClick(function (r, c) {
				var ci = vm.flex.collectionView.items[r];
				if (ci && ci.custCd) {
					ContentsService.openWithUrl('app/chm/member-mgm/member-reg/member-reg.html', {
						custCd: ci.custCd,
						corpCd: ci.corpCd
					});
				}
			});
		};

		//[초기화]
		function initCond() {
			vm.condData = getInitCondData();
		}

		//[조회]
		function query() {
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/memberSearch/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) rows[i].chk = false;
				vm.flex.setData(rows);
			});
			HttpService('/chm/memberSearch/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//url로 메뉴이동 후 실행 (다른 화면에서 조건을 넘겨 열 때)
		function setOpenWithCondData(param) {
			if (param) {
				angular.extend(vm.condData, param);
				query();
			}
		}

		//교인 등록 바로가기
		function openMemberReg() {
			ContentsService.openWithUrl('app/chm/member-mgm/member-reg/member-reg.html');
		}

		//알림톡 대상 추가 : 선택 교인코드 목록을 알림톡·SMS 발송 화면(/chm/msgSendReg)으로 전달
		function addMsgTarget() {
			var custCdList = getCheckedCustCd();
			if (!custCdList.length) { alert('알림톡 대상 교인을 선택하세요.'); return; }
			ContentsService.openWithUrl('app/chm/comm-mgm/msg-send-reg/msg-send-reg.html', {
				custCdList: custCdList
			});
		}

		//선택(체크) 교인코드 목록. 수신동의 '0' 은 제외하고 안내
		function getCheckedCustCd() {
			var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			var list = [], refused = 0;
			for (var i = 0; i < items.length; i++) {
				if (items[i].chk === true || items[i].chk === '1') {
					if (items[i].recvAgreeYn === '0') { refused++; continue; }
					list.push(items[i].custCd);
				}
			}
			if (refused > 0) alert('수신 거부 교인 ' + refused + '명은 대상에서 제외됩니다.');
			return list;
		}

		//초기조회조건
		function getInitCondData() {
			return {
				keyword: '',        // 교인번호/성명
				parishCd: '',       // 교구(하위 포함)
				positionCd: '',     // 직분
				memberSt: '20',     // 정식교인 기본
				ageFr: '',
				ageTo: '',
				dropOutYn: '0'      // 탈퇴 포함
			};
		}
	}
})();
