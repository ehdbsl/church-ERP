/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: bizbee 교회ERP
 * Date : 2026.12.17
 * ProgramName : 예배별 출석 입력 (교회 ERP)  REQ-ORG-F-002
 * 교인 전원을 펼쳐 체크 → 변경 행(add/edit)만 CHM_ATTEND 에 MERGE
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('AttendRegController', AttendRegController);

	AttendRegController.$inject = ['HttpService'];

	function AttendRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.summary  = {};
		//-------------------------------------------------------
		vm.initCond = initCond;
		vm.query    = query;     // [조회]
		vm.save     = save;      // [저장]
		vm.checkAll = checkAll;  // 전체 출석/해제

		vm.flexInitialized = function (sender) {
			// 출석 체크 시 체크인 방식 기본 '수기', 해제 시 체크인시각 비움
			sender.cellEditEnded.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				if (binding !== 'attendYn') return;
				var item = s.rows[e.row].dataItem;
				if (!item) return;
				if (item.attendYn === true || item.attendYn === '1') {
					if (vmerp.isEmpty(item.checkinTp)) item.checkinTp = '10';
				} else {
					item.checkinTime = null;
				}
			});
		};

		function initCond() {
			vm.condData = {
				attendDt: lastSunday(),
				worshipCd: 'S2',       // 주일 2부 예배 기본 (SYS_CODE CHM006)
				parishCd: '',
				custNm: '',
				attendOnlyYn: '0'
			};
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.attendDt)) { alert('예배일을 입력하세요.'); return; }
			if (vmerp.isEmpty(vm.condData.worshipCd)) { alert('예배를 선택하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 출석 정보가 있습니다. 다시 조회하시겠습니까?')) return;

			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/attendReg/query', cond).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) {
					rows[i].attendYn = rows[i].attendYn === '1';
				}
				vm.flex.setData(rows);
			});
			HttpService('/chm/attendReg/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//전체 출석 / 해제 (현재 필터 결과 전체)
		function checkAll(yn) {
			var cv = vm.flex.collectionView;
			if (!cv) return;
			var items = cv.items;
			for (var i = 0; i < items.length; i++) {
				if (!!items[i].attendYn === yn) continue;
				cv.editItem(items[i]);
				items[i].attendYn = yn;
				if (yn && vmerp.isEmpty(items[i].checkinTp)) items[i].checkinTp = '10';
				cv.commitEdit();
			}
			vm.flex.refresh();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('변경된 출석 정보가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;

			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				rows[i].attendYn = (rows[i].attendYn === true || rows[i].attendYn === '1') ? '1' : '0';
				rows[i].attendDt = vm.condData.attendDt;
				rows[i].worshipCd = vm.condData.worshipCd;
			}
			if (!confirm(rows.length + '건의 출석 정보를 저장하시겠습니까?')) return;
			HttpService('/chm/attendReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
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
