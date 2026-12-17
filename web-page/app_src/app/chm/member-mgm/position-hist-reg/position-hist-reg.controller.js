/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 직분 임명·변경 이력 (교회 ERP)  MBR-05  REQ-MBR-F-005
 * CHM_POSITION_HIST 전 교인 조회·편집. 임명 등록 시 이전 현재직분은 서버에서 임명일 전날로 자동 종료,
 * CHM_MEMBER_EXT.POSITION_CD 동기화 (member-reg 직분이력 탭과 같은 규칙)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('PositionHistRegController', PositionHistRegController);

	PositionHistRegController.$inject = ['HttpService'];

	function PositionHistRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.popupOptionCustCd = { chkCustTp: ['41'] };   // 그리드 교인 팝업 : 교인(후원자 41)만
		//-------------------------------------------------------
		vm.initCond  = initCond;
		vm.query     = query;      // [조회]
		vm.addRow    = addRow;     // [추가] = 임명 등록
		vm.deleteRow = deleteRow;  // [삭제]
		vm.save      = save;       // [저장]

		vm.flexInitialized = function (sender) {
			// 임명일 입력 시 같은 교인의 종료일 없는 이전 이력에 안내 (실제 종료는 서버 저장 시 처리)
			sender.cellEditEnded.addHandler(function (s, e) {
				if (e.cancel) return;
				var binding = s.columns[e.col].binding;
				var ci = s.rows[e.row].dataItem;
				if (!ci || binding !== 'frDt' || !ci.frDt || vmerp.isEmpty(ci.custCd)) return;
				if (s.collectionView.itemsAdded.indexOf(ci) < 0) return;
				var items = s.collectionView.sourceCollection;
				for (var i = 0; i < items.length; i++) {
					var it = items[i];
					if (it === ci || it.custCd !== ci.custCd || it.toDt) continue;
					if (s.collectionView.itemsAdded.indexOf(it) >= 0) continue;
					if (new Date(it.frDt) < new Date(ci.frDt)) {
						alert('이전 직분 [' + it.positionCd + ' / ' + toYmd(it.frDt) + '] 은 저장 시 임명일 전날로 종료 처리됩니다.');
					}
				}
			});
		};

		function initCond() {
			var y = new Date().getFullYear();
			vm.condData = {
				custCd: '',
				custNm: '',
				positionCd: '',
				frDt: new Date(y, 0, 1),
				toDt: new Date(y, 11, 31),
				currentOnlyYn: '0'
			};
		}

		//[조회]
		function query() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 직분 이력이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/positionHistReg/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
			});
		}

		//[추가] 임명 등록 : 조회조건의 교인이 있으면 기본값으로
		function addRow() {
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				custCd: vm.condData.custCd || '',
				custNm: vm.condData.custNm || '',
				appointTp: '20',          // 임명 (CHM011)
				frDt: vmerp.getDate(),
				currentYn: '1'
			});
		}

		//[삭제]
		function deleteRow() {
			vm.flex.deleteRow();
		}

		//Date → yyyy-MM-dd (안내 문구용)
		function toYmd(d) {
			if (!d) return '';
			var dt = new Date(d);
			var m = dt.getMonth() + 1, day = dt.getDate();
			return dt.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;

			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				if (r.toDt && r.frDt && new Date(r.toDt) < new Date(r.frDt)) {
					alert('종료일은 임명일 이후여야 합니다. [' + r.custCd + ']');
					return;
				}
			}
			var removeCnt = (flexFormData.remove || []).length;
			if (!confirm('신규/수정 ' + rows.length + '건, 삭제 ' + removeCnt + '건을 저장하시겠습니까?\n(새 임명의 이전 현재직분은 임명일 전날로 종료됩니다)')) return;
			HttpService('/chm/positionHistReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}
	}
})();
