/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 교회별 회사코드 생성 (SaaS 온보딩) (교회 ERP)  SYS-01  REQ-SYS-F-001/002/004
 * 5단계 위저드(ng-show step) : 교회정보 → 템플릿 → 관리자·메뉴 → 미리보기(/previewCopy) → 실행(/execute)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('ChurchOnboardRegController', ChurchOnboardRegController);

	ChurchOnboardRegController.$inject = ['HttpService'];

	function ChurchOnboardRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flexPrev = null;   // 미리보기 그리드
		vm.step     = 1;
		vm.steps    = ['교회 정보', '템플릿 선택', '관리자·메뉴', '초기 데이터', '생성 완료'];
		vm.profile  = {};
		vm.opt      = {};
		vm.admin    = {};
		vm.result   = {};
		vm.denomNm  = '';
		vm.monthComboData = [];
		vm.parishLvComboData = [
			{ code: '2', name: '교구>구역 2단계' },
			{ code: '3', name: '교구>구역>셀 3단계' },
			{ code: '4', name: '교구>구역>셀>소그룹 4단계' }
		];
		vm.menuSetComboData = [
			{ code: 'TPL_CHURCH_MENU', name: '교회 표준 메뉴 (교인·헌금·재정·영수증)' },
			{ code: 'TPL_CHURCH_MENU_MIN', name: '교회 최소 메뉴 (교인·헌금)' }
		];
		//-------------------------------------------------------
		vm.initCond    = initCond;
		vm.query       = query;         // [조회] = 불러오기
		vm.save        = saveProfile;   // [저장] = 중간 저장
		vm.saveProfile = saveProfile;
		vm.goStep      = goStep;
		vm.prev        = prev;
		vm.next        = next;
		vm.previewCopy = previewCopy;
		vm.execute     = execute;
		vm.changeDenom = changeDenom;
		vm.onboardStNm = onboardStNm;

		function initCond() {
			vm.condData = {};
			vm.step = 1;
			vm.profile = { corpCd: '', churchNm: '', denomTp: '10', tplCorpCd: 'TPL_CHURCH', parishLvTp: '3', fiscalFrMm: '01', openDt: null, onboardSt: '10' };
			vm.opt = { copyAcctYn: '1', copyOfferingYn: '1', copyMenuYn: '1', copyLangYn: '1', copyBgtYn: '1', copyParishYn: '1' };
			vm.admin = { adminUserId: '', adminUserNm: '', adminEmail: '', menuSetCd: 'TPL_CHURCH_MENU' };
			vm.result = {};
			vm.denomNm = '예장 통합';
			if (!vm.monthComboData.length) {
				for (var m = 1; m <= 12; m++) vm.monthComboData.push({ code: (m < 10 ? '0' : '') + m, name: m + '월' });
			}
		}

		//불러오기 : 진행 중 온보딩
		function query() {
			if (vmerp.isEmpty(vm.profile.corpCd)) { alert('회사코드를 입력하세요.'); return; }
			HttpService('/chm/churchOnboardReg/query', { corpCd: vm.profile.corpCd }).then(function (response) {
				var p = response.data;
				if (!p) { alert('등록된 교회 프로필이 없습니다. 새로 생성합니다.'); return; }
				angular.extend(vm.profile, p);
				if (vmerp.isEmpty(vm.profile.tplCorpCd)) vm.profile.tplCorpCd = 'TPL_CHURCH';
				if (p.onboardSt == '50') alert('이미 생성 완료된 교회입니다. 템플릿 추가 복사(없는 코드만)가 가능합니다.');
			});
		}

		function goStep(n) {
			if (n > vm.step && !validateStep(vm.step)) return;
			if (n === 4) previewCopy();
			vm.step = n;
		}
		function prev() { if (vm.step > 1) vm.step--; }
		function next() {
			if (!validateStep(vm.step)) return;
			if (vm.step === 1 || vm.step === 2) {
				saveProfile(true).then(function () { vm.step++; });
				return;
			}
			if (vm.step === 3) previewCopy();
			if (vm.step < 5) vm.step++;
		}

		function validateStep(step) {
			if (step === 1) {
				if (vmerp.isEmpty(vm.profile.corpCd)) { alert('회사코드를 입력하세요.'); return false; }
				if (!/^[A-Za-z0-9_]{2,10}$/.test(vm.profile.corpCd)) { alert('회사코드는 영문·숫자 2~10자리입니다.'); return false; }
				if (vmerp.isEmpty(vm.profile.churchNm)) { alert('교회명을 입력하세요.'); return false; }
			}
			if (step === 2 && vmerp.isEmpty(vm.profile.tplCorpCd)) { alert('템플릿 회사코드를 입력하세요.'); return false; }
			if (step === 3) {
				if (vmerp.isEmpty(vm.admin.adminUserId)) { alert('관리자 ID를 입력하세요.'); return false; }
				if (vmerp.isEmpty(vm.admin.adminUserNm)) { alert('관리자 이름을 입력하세요.'); return false; }
			}
			return true;
		}

		//중간 저장 : CHM_CORP_PROFILE MERGE
		function saveProfile(silent) {
			if (!validateStep(1)) return rejected();
			var data = angular.copy(vm.profile);
			data.corpCd = String(data.corpCd).toUpperCase();
			data.onboardSt = vm.step === 1 ? '10' : vm.step === 2 ? '20' : vm.step === 3 ? '30' : data.onboardSt;
			if (data.onboardSt == '50' || vm.profile.onboardSt == '50') data.onboardSt = '50';
			return HttpService('/chm/churchOnboardReg/saveProfile', data).then(function () {
				vm.profile.corpCd = data.corpCd;
				vm.profile.onboardSt = data.onboardSt;
				if (!silent) alert('저장 완료 되었습니다.');
			});
		}

		function rejected() {
			return { then: function () { return this; } };
		}

		//4단계 미리보기
		function previewCopy() {
			var p = angular.extend({ corpCd: vm.profile.corpCd, tplCorpCd: vm.profile.tplCorpCd, adminUserId: vm.admin.adminUserId }, vm.opt);
			HttpService('/chm/churchOnboardReg/previewCopy', p).then(function (response) {
				vm.flexPrev.setData(response.data || []);
			});
		}

		//5단계 실행
		function execute() {
			if (!validateStep(1) || !validateStep(3)) return;
			if (!confirm('[' + vm.profile.corpCd + '] ' + vm.profile.churchNm + ' 교회를 생성하시겠습니까?')) return;
			var data = angular.extend(angular.copy(vm.profile), vm.opt, vm.admin);
			data.corpCd = String(data.corpCd).toUpperCase();
			HttpService('/chm/churchOnboardReg/execute', data).then(function (response) {
				vm.result = response.data || {};
				vm.profile.onboardSt = '50';
				alert(vm.result.message || '생성 완료');
			});
		}

		function changeDenom() {
			var map = { '10': '예장 통합', '20': '예장 합동', '30': '기감', '40': '기장', '50': '성결', '90': '기타' };
			vm.denomNm = map[vm.profile.denomTp] || '';
		}

		function onboardStNm(st) {
			var map = { '10': '작성', '20': '템플릿 선택', '30': '관리자', '40': '초기 데이터', '50': '완료' };
			return map[st] || '';
		}
	}
})();
