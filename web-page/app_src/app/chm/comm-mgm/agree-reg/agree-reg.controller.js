/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 수신동의·거부 관리 (교회 ERP)  COM-04  REQ-COM-F-004
 * 교인별 알림톡/SMS·광고성·이메일 동의 그리드 편집 → CHM_MEMBER_EXT + CHM_AGREE_HIST(변경 채널별)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('AgreeRegController', AgreeRegController);

	AgreeRegController.$inject = ['HttpService', 'ContentsService'];

	function AgreeRegController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flex      = null;   // 교인별 수신동의
		vm.flexHist  = null;   // 동의 이력
		vm.summary   = {};
		vm.histTitle = '';
		vm.channelComboData = [
			{ code: '10', name: '알림톡/SMS' },
			{ code: '20', name: '광고성' },
			{ code: '30', name: '이메일' }
		];
		vm.agreeComboData = [
			{ code: '1', name: '동의' },
			{ code: '0', name: '거부' }
		];
		//-------------------------------------------------------
		vm.initCond        = initCond;
		vm.query           = query;            // [조회]
		vm.save            = save;             // [저장]
		vm.pct             = pct;
		vm.openBulkRequest = openBulkRequest;  // 일괄 동의 요청(알림톡)
		vm.uploadExcel     = uploadExcel;      // 엑셀 업로드 (TODO)

		vm.flexInitialized = function (sender) {
			// 행 선택 → 동의 이력
			sender.selectionChanged.addHandler(function (s) {
				var item = s.collectionView ? s.collectionView.currentItem : null;
				queryHist(item);
			});
			// 거부로 바꾸면 거부일 자동, 동의로 바꾸면 동의일 자동
			sender.cellEditEnded.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (!item) return;
				if (binding === 'recvAgreeYn' || binding === 'adAgreeYn' || binding === 'emailAgreeYn') {
					if (item[binding] === true && vmerp.isEmpty(item.agreeDt)) item.agreeDt = vmerp.getDate();
					if (item[binding] === false && vmerp.isEmpty(item.refuseDt)) item.refuseDt = vmerp.getDate();
				}
			});
		};

		function initCond() {
			vm.condData = { keyword: '', channelTp: '', agreeYn: '', adAgreeYn: '', includeDropYn: '0' };
			vm.summary = {};
		}

		//[조회]
		function query() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 변경이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/agreeReg/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) {
					rows[i].recvAgreeYn = rows[i].recvAgreeYn === '1';
					rows[i].adAgreeYn = rows[i].adAgreeYn === '1';
					rows[i].emailAgreeYn = rows[i].emailAgreeYn === '1';
				}
				vm.flex.setData(rows);
				vm.flexHist.setData([]);
				vm.histTitle = '';
			});
			HttpService('/chm/agreeReg/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		function queryHist(item) {
			if (!item || !item.custCd) { vm.flexHist.setData([]); vm.histTitle = ''; return; }
			vm.histTitle = '— ' + item.custNm;
			vm.flexHist.query('/chm/agreeReg/queryHist', { custCd: item.custCd }).then(function (response) {
				vm.flexHist.setData(response.data || []);
			});
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('변경된 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				rows[i].recvAgreeYn = (rows[i].recvAgreeYn === true || rows[i].recvAgreeYn === '1') ? '1' : '0';
				rows[i].adAgreeYn = (rows[i].adAgreeYn === true || rows[i].adAgreeYn === '1') ? '1' : '0';
				rows[i].emailAgreeYn = (rows[i].emailAgreeYn === true || rows[i].emailAgreeYn === '1') ? '1' : '0';
			}
			if (!confirm(rows.length + '명의 수신동의 정보를 저장하시겠습니까? (변경 채널별 이력이 기록됩니다)')) return;
			HttpService('/chm/agreeReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		function pct(n) {
			var t = vm.summary.totalCnt;
			if (!t) return '0.0';
			return (Math.round((n || 0) / t * 1000) / 10).toFixed(1);
		}

		//일괄 동의 요청(알림톡) : 조회된 교인 중 광고 미동의(수신 동의) 교인을 대상으로 발송 화면 열기
		function openBulkRequest() {
			var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			var custCdList = [];
			for (var i = 0; i < items.length; i++) {
				if (items[i].recvAgreeYn === true && items[i].adAgreeYn !== true) custCdList.push(items[i].custCd);
			}
			if (!custCdList.length) { alert('동의 요청 대상(알림톡 수신 동의 + 광고 미동의 교인)이 없습니다. 먼저 조회하세요.'); return; }
			ContentsService.openWithUrl('app/chm/comm-mgm/msg-send-reg/msg-send-reg.html', {
				custCdList: custCdList,
				templateNm: '수신동의 요청',
				msgTxt: '[교회] #{성명} 성도님, 교회 소식(행사·교육 안내)을 받으시려면 아래 링크에서 수신 동의를 눌러주세요.'
			});
		}

		//엑셀 업로드
		function uploadExcel() {
			// TODO: mig-mgm 엑셀 업로드 재사용 → 교인번호·채널별 동의값·동의방법 검증 후 save 와 동일 처리
			alert('엑셀 업로드는 공통 엑셀 업로드(mig-mgm) 연동 후 제공됩니다.');
		}
	}
})();
