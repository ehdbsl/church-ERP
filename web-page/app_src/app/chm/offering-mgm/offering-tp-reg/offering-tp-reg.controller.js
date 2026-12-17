/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 헌금 종류·목적 코드 관리 (교회 ERP)  DON-01 / REQ-DON-F-001, REQ-DON-F-002
 * CHM_OFFERING_TP 그리드 CRUD + 표준 코드 세팅(TPL_CHURCH 복사)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('OfferingTpRegController', OfferingTpRegController);

	OfferingTpRegController.$inject = ['HttpService'];

	function OfferingTpRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.popupOptionAcctCd = { writeYn: '1' };   // 계정조회 팝업 : 기표 가능 계정만
		//-------------------------------------------------------
		vm.initCond     = initCond;
		vm.query        = query;        // [조회]
		vm.addRow       = addRow;       // [추가]
		vm.deleteRow    = deleteRow;    // [삭제]
		vm.save         = save;         // [저장]
		vm.copyStandard = copyStandard; // 표준 코드 세팅

		vm.flexInitialized = function (sender) {
			// 기존 행은 헌금코드(PK) 수정 불가
			sender.beginningEdit.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (binding === 'offeringCd' && item && !vmerp.isEmpty(item.insertDatetime)) e.cancel = true;
			});
			query();
		};

		function initCond() {
			vm.condData = { useYn: vmerp.USE.Y, offeringGrp: '' };
		}

		//[조회]
		function query() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 자료가 있습니다. 다시 조회하시겠습니까?')) return;
			vm.flex.query('/chm/offeringTpReg/query', angular.copy(vm.condData)).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) {
					rows[i].receiptYn  = rows[i].receiptYn === '1';
					rows[i].bulletinYn = rows[i].bulletinYn === '1';
					rows[i].useYn      = rows[i].useYn === '1';
				}
				vm.flex.setData(rows);
			});
		}

		//[추가]
		function addRow() {
			var items = vm.flex.collectionView ? vm.flex.collectionView.items : [];
			var maxSort = 0;
			for (var i = 0; i < items.length; i++) maxSort = Math.max(maxSort, parseInt(items[i].sortSeq || 0, 10));
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				offeringGrp: vm.condData.offeringGrp || '10',
				receiptYn: true,
				bulletinYn: true,
				useYn: true,
				depositMethodTp: '10',   // 현금 (SFI041)
				sortSeq: maxSort + 1
			});
		}

		//[삭제] : 사용 이력 있는 행은 서버에서 거부되므로 미리 안내
		function deleteRow() {
			var ci = vm.flex.collectionView ? vm.flex.collectionView.currentItem : null;
			if (ci && parseInt(ci.useCnt || 0, 10) > 0) {
				alert('헌금 입력 이력이 ' + ci.useCnt + '건 있는 종류입니다. 삭제 대신 사용여부를 해제하세요.');
				return;
			}
			vm.flex.deleteRow();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				r.receiptYn  = (r.receiptYn === true || r.receiptYn === '1') ? '1' : '0';
				r.bulletinYn = (r.bulletinYn === true || r.bulletinYn === '1') ? '1' : '0';
				r.useYn      = (r.useYn === true || r.useYn === '1') ? '1' : '0';
			}
			HttpService('/chm/offeringTpReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//표준 코드 세팅
		function copyStandard() {
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 자료가 있습니다. 먼저 저장하세요.'); return; }
			if (!confirm('교회 표준 헌금 종류(십일조·주정·감사·절기·선교·구제·건축·작정)를 현재 교회에 복사합니다.\n이미 있는 코드는 건너뜁니다. 실행하시겠습니까?')) return;
			HttpService('/chm/offeringTpReg/copyStandard', {}).then(function (response) {
				var cnt = response && response.data != null ? response.data : response;
				alert('표준 코드 ' + (isNaN(parseInt(cnt, 10)) ? '' : cnt + '건 ') + '세팅 완료 되었습니다.');
				query();
			});
		}
	}
})();
