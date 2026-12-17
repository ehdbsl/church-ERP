/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: bizbee 교회ERP
 * Date : 2026.12.17
 * ProgramName : 헌금 봉투 빠른 입력 (교회 ERP)  REQ-DON-F-004 / REQ-SYS-NF-005
 * 원본 : fim/spns-mgm/donation-reg (후원금등록) 그리드 입력. 헌금 원장 = FIM_SUPPORT_RECEIVE + CHM_OFFERING
 * 키보드 : 마지막 열(메모)에서 Enter → 다음 봉투 행 자동 추가(기본값 복사)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('OfferingQuickRegController', OfferingQuickRegController);

	OfferingQuickRegController.$inject = ['HttpService'];

	function OfferingQuickRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;   // 헌금 입력 그리드
		vm.flexSum  = null;   // 종류별 소계
		vm.summary  = { total: {}, closeYn: '0' };
		vm.popupOptionCustCd = { chkCustTp: ['41'] };   // 거래처조회 팝업 : 후원자(교인)만
		//-------------------------------------------------------
		vm.initCond  = initCond;
		vm.query     = query;      // [조회]
		vm.addRow    = addRow;     // [추가]
		vm.deleteRow = deleteRow;  // [삭제]
		vm.save      = save;       // [저장]

		vm.flexInitialized = function (sender) {
			// 교인코드 입력 후 자동완성(단일 후보면 확정, 복수면 팝업 안내)
			sender.cellEditEnded.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (!item) return;
				if (binding === 'custCdSponsor' && !vmerp.isEmpty(item.custCdSponsor)) {
					resolveMember(item, s);
				}
				if (binding === 'unsignedYn' && (item.unsignedYn === true || item.unsignedYn === '1')) {
					item.custCdSponsor = null;
					item.sponsorNm = '무명';
					item.parishNm = '';
				}
			});
			// 메모 열에서 Enter → 다음 행 추가
			sender.hostElement.addEventListener('keydown', function (e) {
				if (e.keyCode !== 13) return;
				var col = sender.columns[sender.selection.col];
				if (!col || col.binding !== 'memoTxt') return;
				if (sender.selection.row !== sender.rows.length - 1) return;
				e.preventDefault();
				addRow();
			}, true);
		};

		function initCond() {
			vm.condData = {
				supportDt: lastSunday(),
				worshipCd: 'S2',
				batchNo: '',
				defaultOfferingCd: 'OF01',       // 주일헌금 (02_CHM_SEED_CODE.sql)
				defaultDepositMethodTp: '10'     // 현금 (SFI041)
			};
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.supportDt)) { alert('헌금일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 헌금이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/offeringQuickReg/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) rows[i].unsignedYn = rows[i].unsignedYn === '1';
				vm.flex.setData(rows);
			});
			querySummary();
		}

		function querySummary() {
			HttpService('/chm/offeringQuickReg/querySummary', angular.copy(vm.condData)).then(function (response) {
				vm.summary = response.data || { total: {}, closeYn: '0' };
				vm.flexSum.setData(vm.summary.byType || []);
			});
		}

		//[추가] : 조회조건 기본값 복사
		function addRow() {
			if (vmerp.isEmpty(vm.condData.supportDt) || vmerp.isEmpty(vm.condData.worshipCd)) {
				alert('헌금일과 예배를 먼저 선택하세요.');
				return;
			}
			if (vm.summary.closeYn == '1') { alert('마감된 주차입니다. 주차 마감 해제 후 입력하세요.'); return; }
			var last = vm.flex.collectionView && vm.flex.collectionView.items.length
				? vm.flex.collectionView.items[vm.flex.collectionView.items.length - 1] : null;
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				supportDt: vm.condData.supportDt,
				worshipCd: vm.condData.worshipCd,
				batchNo: vm.condData.batchNo,
				envelopeNo: nextEnvelopeNo(last),
				unsignedYn: false,
				offeringCd: last ? last.offeringCd : vm.condData.defaultOfferingCd,
				depositMethodTp: last ? last.depositMethodTp : vm.condData.defaultDepositMethodTp,
				uoaCd: vmerp.uoaCd(),
				regDt: vmerp.getDate(),
				regDeptCd: vmerp.deptCd(),
				regEmpNo: vmerp.empNo()
			});
			// 새 행 교인코드 셀로 포커스
			var grid = vm.flex;
			var rowIdx = grid.rows.length - 1;
			var colIdx = grid.columns.getColumn('custCdSponsor').index;
			grid.select(rowIdx, colIdx);
			grid.startEditing(true, rowIdx, colIdx);
		}

		function nextEnvelopeNo(last) {
			if (!last || vmerp.isEmpty(last.envelopeNo)) return '';
			var m = String(last.envelopeNo).match(/^(.*?)(\d+)$/);
			if (!m) return '';
			var n = String(parseInt(m[2], 10) + 1);
			while (n.length < m[2].length) n = '0' + n;
			return m[1] + n;
		}

		//[삭제]
		function deleteRow() {
			if (vm.summary.closeYn == '1') { alert('마감된 주차입니다.'); return; }
			vm.flex.deleteRow();
		}

		//교인코드 → 성명·교구 자동 채움 (후보 1건이면 확정)
		function resolveMember(item, grid) {
			HttpService('/chm/offeringQuickReg/queryMember', { keyword: item.custCdSponsor }).then(function (response) {
				var list = response.data || [];
				var exact = null;
				for (var i = 0; i < list.length; i++) {
					if (String(list[i].custCd).toUpperCase() === String(item.custCdSponsor).toUpperCase()) { exact = list[i]; break; }
				}
				var pick = exact || (list.length === 1 ? list[0] : null);
				grid.collectionView.editItem(item);
				if (pick) {
					item.custCdSponsor = pick.custCd;
					item.sponsorNm = pick.custNm;
					item.parishNm = pick.parishNm;
					item.unsignedYn = false;
				} else if (list.length > 1) {
					item.sponsorNm = '';
					item.parishNm = '';
					alert('동명이인 ' + list.length + '명. 교인코드 셀의 팝업에서 교구·생년으로 확인해 선택하세요.');
				} else {
					item.sponsorNm = '';
					item.parishNm = '';
					alert('교인을 찾을 수 없습니다. [' + item.custCdSponsor + ']');
				}
				grid.collectionView.commitEdit();
				grid.refresh();
			});
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;

			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				r.unsignedYn = (r.unsignedYn === true || r.unsignedYn === '1') ? '1' : '0';
				if (r.unsignedYn === '0' && vmerp.isEmpty(r.custCdSponsor)) {
					alert((i + 1) + '번째 행 : 교인을 선택하거나 무기명을 체크하세요.');
					return;
				}
				if (!(parseFloat(r.supportAmt) > 0)) {
					alert((i + 1) + '번째 행 : 금액은 0보다 커야 합니다.');
					return;
				}
			}
			var removeCnt = (flexFormData.remove || []).length;
			if (!confirm('신규/수정 ' + rows.length + '건, 삭제 ' + removeCnt + '건을 저장하시겠습니까?')) return;
			HttpService('/chm/offeringQuickReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		function lastSunday() {
			var d = new Date();
			d.setHours(0, 0, 0, 0);
			d.setDate(d.getDate() - d.getDay());
			return d;
		}
	}
})();
