/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 장기 결석자 자동 추출 (교회 ERP)  ORG-03  REQ-ORG-F-003
 * 추출(CHM_ATTEND 집계 → CHM_ABSENT MERGE, 배치 대용) + 조회 + 처리상태·조치·비고 편집 + 심방 요청 생성
 * TODO: batch-mgm 주간 스케줄, 알림톡 발송 API
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('AbsentSearchController', AbsentSearchController);

	AbsentSearchController.$inject = ['HttpService', 'ContentsService'];

	function AbsentSearchController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flex      = null;
		vm.weeksList = [
			{ cd: 3, nm: '3주 이상' },
			{ cd: 4, nm: '4주 이상' },
			{ cd: 6, nm: '6주 이상' },
			{ cd: 8, nm: '8주 이상' },
			{ cd: 12, nm: '12주 이상' }
		];
		//-------------------------------------------------------
		vm.initCond    = initCond;
		vm.query       = query;        // [조회]
		vm.save        = save;         // [저장] 처리상태·조치·비고
		vm.extract     = extract;      // 추출 실행 (집계)
		vm.createVisit = createVisit;  // 심방 요청 생성
		vm.sendMsg     = sendMsg;      // 알림톡 발송 화면으로 전달

		vm.flexInitialized = function (sender) {
			// 더블클릭 → 교인 등록
			sender.vmDblClick(function (r, c) {
				var ci = vm.flex.collectionView.items[r];
				if (ci && ci.custCd) {
					ContentsService.openWithUrl('app/chm/member-mgm/member-reg/member-reg.html', { custCd: ci.custCd, corpCd: ci.corpCd });
				}
			});
		};

		function initCond() {
			vm.condData = {
				baseDt: lastSunday(),
				absentWeeks: 4,
				worshipCd: '',
				parishCd: '',
				procSt: '10'
			};
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.baseDt)) { alert('기준일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 처리 내역이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/absentSearch/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) rows[i].chk = false;
				vm.flex.setData(rows);
			});
		}

		//추출 실행 : 기준일·주수로 집계해 CHM_ABSENT 에 반영
		function extract() {
			if (vmerp.isEmpty(vm.condData.baseDt)) { alert('기준일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 처리 내역이 있습니다. 먼저 저장하세요.'); return; }
			if (!confirm('기준일 기준 ' + vm.condData.absentWeeks + '주 이상 결석자를 집계합니다.\n(처리중인 행의 처리상태는 유지됩니다) 진행하시겠습니까?')) return;
			HttpService('/chm/absentSearch/extract', {
				baseDt: vm.condData.baseDt,
				absentWeeks: vm.condData.absentWeeks,
				worshipCd: vm.condData.worshipCd
			}).then(function (response) {
				alert('집계 완료 : ' + (response.data || 0) + '건 반영');
				query();
			});
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('변경된 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = flexFormData.edit || [];
			if (!confirm(rows.length + '건의 처리 내역을 저장하시겠습니까?')) return;
			HttpService('/chm/absentSearch/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//심방 요청 생성 : 선택 행 → CHM_VISIT 신규 + 처리상태 심방예정
		function createVisit() {
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 처리 내역이 있습니다. 먼저 저장하세요.'); return; }
			var list = getChecked();
			if (!list.length) { alert('심방 요청을 생성할 결석자를 선택하세요.'); return; }
			var rows = [], already = 0;
			for (var i = 0; i < list.length; i++) {
				if (!vmerp.isEmpty(list[i].visitSeq)) { already++; continue; }
				rows.push({ baseDt: list[i].baseDt, custCd: list[i].custCd });
			}
			if (already > 0) alert('이미 심방일지가 연결된 ' + already + '건은 제외됩니다.');
			if (!rows.length) return;
			if (!confirm(rows.length + '건의 심방 요청(심방·상담 일지)을 생성하시겠습니까?')) return;
			HttpService('/chm/absentSearch/createVisit', { rows: rows }).then(function (response) {
				alert((response.data || 0) + '건 생성 완료. 심방·상담 일지 화면에서 확인하세요.');
				query();
			});
		}

		//알림톡 발송 → 발송 화면(/chm/msgSendReg)에 선택 교인 전달
		function sendMsg() {
			var list = getChecked();
			if (!list.length) { alert('발송 대상 교인을 선택하세요.'); return; }
			var custCdList = [], refused = 0;
			for (var i = 0; i < list.length; i++) {
				if (list[i].recvAgreeYn === '0') { refused++; continue; }
				custCdList.push(list[i].custCd);
			}
			if (refused > 0) alert('수신 거부 교인 ' + refused + '명은 제외됩니다.');
			if (!custCdList.length) return;
			ContentsService.openWithUrl('app/chm/comm-mgm/msg-send-reg/msg-send-reg.html', { custCdList: custCdList });
		}

		function getChecked() {
			var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			var list = [];
			for (var i = 0; i < items.length; i++) {
				if (items[i].chk === true || items[i].chk === '1') list.push(items[i]);
			}
			return list;
		}

		//직전(또는 당일) 일요일
		function lastSunday() {
			var d = new Date();
			d.setHours(0, 0, 0, 0);
			d.setDate(d.getDate() - d.getDay());
			return d;
		}
	}
})();
