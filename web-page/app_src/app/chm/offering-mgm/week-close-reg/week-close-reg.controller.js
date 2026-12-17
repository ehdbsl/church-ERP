/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 헌금 주차 마감 (교회 ERP)  DON-05 / REQ-DON-F-005, REQ-DON-F-009
 * 주차(일요일 시작) 선택 → 종류별 대사(실물·입금 합계 입력) → 대사 검증 → 마감 실행 / 해제
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('WeekCloseRegController', WeekCloseRegController);

	WeekCloseRegController.$inject = ['HttpService', 'ContentsService'];

	function WeekCloseRegController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flex      = null;      // 종류별 대사 그리드
		vm.years     = [];
		vm.weeks     = [];
		vm.header    = { closeYn: '0' };
		vm.checklist = {};
		//-------------------------------------------------------
		vm.initCond     = initCond;
		vm.queryWeeks   = queryWeeks;   // 연도 변경 → 주차 목록
		vm.query        = query;        // [조회]
		vm.verify       = verify;       // 대사 검증(저장)
		vm.close        = close;        // 마감 실행
		vm.reopen       = reopen;       // 마감 해제
		vm.openBulletin = openBulletin; // 주보 집계표 화면
		vm.setOpenWithCondData = setOpenWithCondData; // url 이동 파라미터

		vm.flexInitialized = function (sender) {
			// 실물·입금 합계 수정 → 차액·상태 즉시 반영
			sender.cellEditEnded.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (!item || binding !== 'actualAmt') return;
				item.diffAmt = (parseFloat(item.inputAmt) || 0) - (parseFloat(item.actualAmt) || 0);
				item.stateTxt = item.diffAmt === 0 ? '✔' : '⚠';
			});
			queryWeeks(true);
		};

		function initCond() {
			var y = new Date().getFullYear();
			vm.years = [y + 1, y, y - 1, y - 2];
			vm.condData = { closeYear: y, closeWeek: null };
		}

		//url로 메뉴이동 후 실행 (closeYear, closeWeek)
		function setOpenWithCondData(param) {
			if (!param) return;
			if (param.closeYear) vm.condData.closeYear = parseInt(param.closeYear, 10);
			if (param.closeWeek) vm.condData.closeWeek = parseInt(param.closeWeek, 10);
			queryWeeks(false);
		}

		//연도의 주차 목록 (서버 생성) → 기본 선택 = 오늘이 속한 주차(또는 마지막)
		function queryWeeks(selectCurrent) {
			HttpService('/chm/weekCloseReg/queryWeeks', { closeYear: String(vm.condData.closeYear) }).then(function (response) {
				vm.weeks = response.data || [];
				for (var i = 0; i < vm.weeks.length; i++) {
					vm.weeks[i].frDt = toDate(vm.weeks[i].frDt);
					vm.weeks[i].toDt = toDate(vm.weeks[i].toDt);
				}
				var pick = null;
				if (selectCurrent) {
					var today = new Date(); today.setHours(0, 0, 0, 0);
					for (var j = 0; j < vm.weeks.length; j++) {
						if (vm.weeks[j].frDt <= today && today <= vm.weeks[j].toDt) { pick = vm.weeks[j]; break; }
					}
				} else {
					pick = currentWeek();
				}
				if (!pick && vm.weeks.length) pick = vm.weeks[vm.weeks.length - 1];
				vm.condData.closeWeek = pick ? pick.closeWeek : null;
				if (pick) query();
			});
		}

		function currentWeek() {
			for (var i = 0; i < vm.weeks.length; i++) {
				if (vm.weeks[i].closeWeek === vm.condData.closeWeek) return vm.weeks[i];
			}
			return null;
		}

		function keyParam() {
			var w = currentWeek();
			if (!w) return null;
			return { closeYear: String(vm.condData.closeYear), closeWeek: w.closeWeek, frDt: fmtDate(w.frDt), toDt: fmtDate(w.toDt) };
		}

		//yyyy-MM-dd (시간대 오차 방지를 위해 문자열로 전송)
		function fmtDate(d) {
			if (!d) return null;
			var m = d.getMonth() + 1, day = d.getDate();
			return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
		}

		//[조회]
		function query() {
			var p = keyParam();
			if (!p) { alert('마감 주차를 선택하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장(검증)하지 않은 대사 금액이 있습니다. 다시 조회하시겠습니까?')) return;
			HttpService('/chm/weekCloseReg/query', p).then(function (response) {
				var data = response.data || {};
				vm.header = data.header || { closeYn: '0' };
				vm.header.frDt = toDate(vm.header.frDt);
				vm.header.toDt = toDate(vm.header.toDt);
				vm.checklist = data.checklist || {};
				var rows = data.dtl || [];
				for (var i = 0; i < rows.length; i++) {
					rows[i].stateTxt = rows[i].savedYn !== '1' ? '－' : ((parseFloat(rows[i].diffAmt) || 0) === 0 ? '✔' : '⚠');
				}
				vm.flex.setData(rows);
				vm.flex.isReadOnly = vm.header.closeYn == '1';
			});
		}

		//대사 검증 : 그리드 전체 행을 DTL 로 저장 (입력합계는 서버 재집계)
		function verify() {
			var p = keyParam();
			if (!p) { alert('마감 주차를 선택하세요.'); return; }
			var items = vm.flex.collectionView ? vm.flex.collectionView.items : [];
			if (!items.length) { alert('해당 주차에 집계할 헌금이 없습니다.'); return; }
			var dtlList = [];
			for (var i = 0; i < items.length; i++) {
				dtlList.push({
					offeringCd: items[i].offeringCd,
					actualAmt: parseFloat(items[i].actualAmt) || 0,
					acctCd: items[i].acctCd,
					remarkTxt: items[i].remarkTxt
				});
			}
			p.dtlList = dtlList;
			p.confirmEmpNo = vm.header.confirmEmpNo;
			p.remarkTxt = vm.header.remarkTxt;
			HttpService('/chm/weekCloseReg/verify', p).then(function () {
				alert('대사 검증(저장) 완료 되었습니다. 차액을 확인하세요.');
				query();
			});
		}

		//마감 실행
		function close() {
			var p = keyParam();
			if (!p) { alert('마감 주차를 선택하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('수정한 대사 금액이 있습니다. 먼저 [대사 검증]을 실행하세요.'); return; }
			if (vm.checklist.verifiedYn !== '1') { alert('[대사 검증]을 먼저 실행하세요.'); return; }
			if (vm.checklist.diffOkYn !== '1') { alert('종류별 대사 차액이 있습니다. (' + vm.checklist.diffAmt + ')'); return; }
			if (vm.checklist.unmatchedOkYn !== '1') { alert('미매칭 교인 헌금이 ' + vm.checklist.unmatchedCnt + '건 있습니다.'); return; }
			if (vm.checklist.cmsOkYn !== '1' && !confirm('CMS 출금 미처리 건이 ' + vm.checklist.cmsPendingCnt + '건 있습니다. 그래도 마감하시겠습니까?')) return;
			if (!confirm(p.closeYear + '년 ' + p.closeWeek + '주차를 마감합니다. 마감 후 헌금 수정은 마감 해제가 필요합니다. 실행하시겠습니까?')) return;
			p.confirmEmpNo = vm.header.confirmEmpNo;
			p.remarkTxt = vm.header.remarkTxt;
			HttpService('/chm/weekCloseReg/close', p).then(function () {
				alert('마감 완료 되었습니다.');
				queryWeeks(false);
			});
		}

		//마감 해제
		function reopen() {
			var p = keyParam();
			if (!p) { alert('마감 주차를 선택하세요.'); return; }
			if (!confirm(p.closeYear + '년 ' + p.closeWeek + '주차 마감을 해제하시겠습니까? (권한자만 가능)')) return;
			HttpService('/chm/weekCloseReg/reopen', p).then(function () {
				alert('마감 해제 되었습니다.');
				queryWeeks(false);
			});
		}

		//주보 집계표 (DON-09)
		function openBulletin() {
			var p = keyParam();
			ContentsService.openWithUrl('app/chm/offering-mgm/bulletin-report/bulletin-report.html', p ? { closeYear: p.closeYear, closeWeek: p.closeWeek } : null);
		}

		function toDate(v) {
			if (!v) return null;
			if (v instanceof Date) return v;
			var d = new Date(v);
			return isNaN(d.getTime()) ? null : d;
		}
	}
})();
