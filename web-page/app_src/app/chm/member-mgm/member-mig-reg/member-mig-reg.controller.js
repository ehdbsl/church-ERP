/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 교인 데이터 일괄 이관(엑셀) (교회 ERP)  MBR-09  REQ-MBR-F-009
 * 그리드 붙여넣기/행추가 → 저장(CHM_MIG_MEMBER) → 검증(/validate) → 이관(/execute)
 * TODO: 엑셀 파일 업로드 파싱(mig-mgm 재사용)·양식 다운로드·오류 엑셀 내려받기
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('MemberMigRegController', MemberMigRegController);

	MemberMigRegController.$inject = ['HttpService'];

	function MemberMigRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.summary  = {};
		vm.validStList = [
			{ cd: '',   nm: '전체' },
			{ cd: '10', nm: '정상' },
			{ cd: '20', nm: '경고' },
			{ cd: '30', nm: '오류' },
			{ cd: '40', nm: '이관완료' }
		];
		//-------------------------------------------------------
		vm.initCond  = initCond;
		vm.query     = query;       // [조회]
		vm.addRow    = addRow;      // [추가]
		vm.deleteRow = deleteRow;   // [삭제]
		vm.save      = save;        // [저장] 그리드 → CHM_MIG_MEMBER
		vm.newMigSeq = newMigSeq;   // 신규 회차 채번
		vm.validate  = validate;    // 검증 실행
		vm.execute   = execute;     // 이관 실행
		vm.uploadExcel      = uploadExcel;       // TODO 엑셀 업로드
		vm.downloadTemplate = downloadTemplate;  // TODO 양식 다운로드

		function initCond() {
			vm.condData = { migSeq: '', validSt: '', dupActionTp: '10' };
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.migSeq)) { alert('이관 회차를 입력하거나 신규 회차를 채번하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 행이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/memberMigReg/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
			});
			querySummary();
		}

		function querySummary() {
			HttpService('/chm/memberMigReg/querySummary', angular.copy(vm.condData)).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//신규 회차 채번
		function newMigSeq() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 행이 있습니다. 새 회차를 시작하시겠습니까?')) return;
			HttpService('/chm/memberMigReg/getNewMigSeq', {}).then(function (response) {
				vm.condData.migSeq = response.data;
				vm.condData.validSt = '';
				vm.flex.setData([]);
				vm.summary = {};
			});
		}

		//[추가] : 행 번호 자동 증가. 엑셀 붙여넣기 시에도 행추가 후 붙여넣기
		function addRow() {
			if (vmerp.isEmpty(vm.condData.migSeq)) { alert('먼저 신규 회차를 채번하세요.'); return; }
			var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			var max = 0;
			for (var i = 0; i < items.length; i++) {
				var n = parseInt(items[i].rowNo, 10);
				if (!isNaN(n) && n > max) max = n;
			}
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				migSeq: vm.condData.migSeq,
				rowNo: max + 1,
				validSt: '10'
			});
		}

		//[삭제]
		function deleteRow() {
			var ci = vm.flex.collectionView.currentItem;
			if (ci && ci.validSt === '40') { alert('이관 완료된 행은 삭제할 수 없습니다.'); return; }
			vm.flex.deleteRow();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				rows[i].migSeq = vm.condData.migSeq;
			}
			HttpService('/chm/memberMigReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다. [검증 실행]으로 검증하세요.');
				query();
			});
		}

		//검증 실행
		function validate() {
			if (vmerp.isEmpty(vm.condData.migSeq)) { alert('이관 회차를 입력하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 행이 있습니다. 먼저 저장하세요.'); return; }
			HttpService('/chm/memberMigReg/validate', { migSeq: vm.condData.migSeq, dupActionTp: vm.condData.dupActionTp })
				.then(function (response) {
					var r = response.data || {};
					alert('검증 완료 : 정상 ' + (r.okCnt || 0) + ' / 경고 ' + (r.warnCnt || 0) + ' / 오류 ' + (r.errCnt || 0));
					query();
				});
		}

		//이관 실행 : 정상·경고만. 오류 행은 제외
		function execute() {
			if (vmerp.isEmpty(vm.condData.migSeq)) { alert('이관 회차를 입력하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 행이 있습니다. 먼저 저장·검증하세요.'); return; }
			var target = (vm.summary.okCnt || 0) + (vm.summary.warnCnt || 0);
			if (!target) { alert('이관할 정상·경고 행이 없습니다. 검증을 먼저 실행하세요.'); return; }
			var dupNm = vm.condData.dupActionTp === '20' ? '건너뛰기' : '덮어쓰기';
			if (!confirm('정상·경고 ' + target + '행을 이관합니다. (오류 ' + (vm.summary.errCnt || 0) + '행 제외, 중복 교인번호 ' + dupNm + ')\n진행하시겠습니까?')) return;
			HttpService('/chm/memberMigReg/execute', { migSeq: vm.condData.migSeq, dupActionTp: vm.condData.dupActionTp })
				.then(function (response) {
					var r = response.data || {};
					alert('이관 완료 : 신규 ' + (r.insertCnt || 0) + ' / 덮어쓰기 ' + (r.updateCnt || 0) + ' / 건너뜀 ' + (r.skipCnt || 0) + '\n다음 단계 : 헌금 이관');
					query();
				});
		}

		// TODO: 엑셀 파일 업로드 → 서버 파싱(mig-mgm 엑셀 업로드 재사용) → CHM_MIG_MEMBER 적재
		function uploadExcel() {
			alert('엑셀 업로드는 준비중입니다.\n엑셀에서 행을 복사해 그리드에 붙여넣은 뒤 저장 → 검증 → 이관 순서로 진행하세요.');
		}

		// TODO: 이관 양식(xlsx) 다운로드
		function downloadTemplate() {
			alert('양식 다운로드는 준비중입니다.\n열 순서 : 행, 교인번호, 성명, 성별(남/여), 생년월일, 휴대폰, 이메일, 주소, 교구, 직분, 등록일, 세대주 번호, 세대주 관계');
		}
	}
})();
