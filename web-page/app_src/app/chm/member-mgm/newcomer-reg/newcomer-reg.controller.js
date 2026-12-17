/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 새가족 등록·정착 관리 (교회 ERP)  MBR-06  REQ-MBR-F-006
 * 새가족(MEMBER_ST '10') 명단 + 4단계 완료일 피벗 편집 → CHM_NEWCOMER_STEP MERGE, 정식교인 전환
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('NewcomerRegController', NewcomerRegController);

	NewcomerRegController.$inject = ['HttpService', 'ContentsService'];

	function NewcomerRegController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.summary  = {};
		//-------------------------------------------------------
		vm.initCond      = initCond;
		vm.query         = query;          // [조회]
		vm.save          = save;           // [저장]
		vm.convert       = convert;        // 정식교인 전환
		vm.openMemberReg = openMemberReg;  // 신규 등록 (교인 등록 화면)
		vm.sendMsg       = sendMsg;        // 알림톡 발송 (선택 교인 → 발송 화면)

		vm.flexInitialized = function (sender) {
			// 단계 완료일 입력 시 관리상태 자동 보정 (1~3단계 → 교육중, 4단계 → 전환대기)
			sender.cellEditEnded.addHandler(function (s, e) {
				if (e.cancel) return;
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (!item || binding.indexOf('step') !== 0) return;
				if (item.step40Dt) item.newcomerSt = '40';
				else if ((item.step10Dt || item.step20Dt || item.step30Dt) && (item.newcomerSt === '10' || vmerp.isEmpty(item.newcomerSt))) item.newcomerSt = '20';
			});
			// 더블클릭 → 교인 등록
			sender.vmDblClick(function (r, c) {
				var ci = vm.flex.collectionView.items[r];
				if (ci && ci.custCd) {
					ContentsService.openWithUrl('app/chm/member-mgm/member-reg/member-reg.html', { custCd: ci.custCd, corpCd: ci.corpCd });
				}
			});
		};

		function initCond() {
			var d = new Date();
			var qStartMonth = Math.floor(d.getMonth() / 3) * 3;
			vm.condData = {
				entryDtFr: new Date(d.getFullYear(), qStartMonth, 1),   // 이번 분기 시작
				entryDtTo: vmerp.getDate(),
				newcomerStep: '',
				newcomerSt: '',
				pastorEmpNo: '',
				pastorEmpNm: '',
				parishCd: ''
			};
		}

		//[조회]
		function query() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 자료가 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/newcomerReg/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) rows[i].chk = false;
				vm.flex.setData(rows);
			});
			HttpService('/chm/newcomerReg/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//[저장] 단계 완료일·담당·상태·비고
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('변경된 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				var dts = [r.step10Dt, r.step20Dt, r.step30Dt, r.step40Dt];
				var prev = null;
				for (var s = 0; s < dts.length; s++) {
					if (!dts[s]) continue;
					if (prev && new Date(dts[s]) < new Date(prev)) {
						alert(r.custNm + ' : ' + (s + 1) + '단계 완료일이 이전 단계보다 빠릅니다.');
						return;
					}
					prev = dts[s];
				}
			}
			if (!confirm(rows.length + '건을 저장하시겠습니까?')) return;
			HttpService('/chm/newcomerReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//정식교인 전환 : 선택 행 (새가족만)
		function convert() {
			if (vm.flex.hasChangeData()) { alert('먼저 저장한 뒤 전환하세요.'); return; }
			var list = getChecked();
			if (!list.length) { alert('전환할 새가족을 선택하세요.'); return; }
			var custCdList = [];
			for (var i = 0; i < list.length; i++) {
				if (list[i].memberSt !== '10') { alert(list[i].custNm + ' 은(는) 이미 전환된 교인입니다.'); return; }
				custCdList.push(list[i].custCd);
			}
			if (!confirm(custCdList.length + '명을 정식교인으로 전환하시겠습니까?\n(교인상태=정식교인, 관리상태=정착완료, 단계=4단계 수료)')) return;
			HttpService('/chm/newcomerReg/convert', { custCdList: custCdList }).then(function (response) {
				alert(response.data + '명 전환 완료.');
				query();
			});
		}

		//신규 등록 → 교인 등록 화면
		function openMemberReg() {
			ContentsService.openWithUrl('app/chm/member-mgm/member-reg/member-reg.html');
		}

		//알림톡 발송 → 발송 화면(/chm/msgSendReg)에 선택 교인 전달
		function sendMsg() {
			var list = getChecked();
			if (!list.length) { alert('발송 대상 교인을 선택하세요.'); return; }
			var custCdList = [];
			for (var i = 0; i < list.length; i++) custCdList.push(list[i].custCd);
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
	}
})();
