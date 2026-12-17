/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 주보용 헌금 집계표 (교회 ERP)  DON-09 / REQ-DON-F-009
 * 주차·종류 집계 + 전주 대비 + 명단(마스킹) + 연초 누적 → 미리보기 HTML, 인쇄(window.print). PDF·메일은 TODO
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('BulletinReportController', BulletinReportController);

	BulletinReportController.$inject = ['HttpService'];

	function BulletinReportController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;      // 종류별 합계 그리드
		vm.years    = [];
		vm.weeks    = [];
		vm.report   = null;      // 미리보기 데이터
		//-------------------------------------------------------
		vm.initCond   = initCond;
		vm.queryWeeks = queryWeeks;
		vm.query      = query;   // [조회] = 미리보기
		vm.print      = print;   // 인쇄
		vm.pdf        = pdf;     // PDF (TODO)
		vm.mail       = mail;    // 주보 담당자 메일 (TODO)
		vm.setOpenWithCondData = setOpenWithCondData;

		vm.flexInitialized = function () {
			queryWeeks(true);
		};

		function initCond() {
			var y = new Date().getFullYear();
			vm.years = [y + 1, y, y - 1, y - 2];
			vm.condData = { closeYear: y, closeWeek: null, formTp: 'A', maskYn: '1', compareYn: '1' };
		}

		//DON-05 등에서 url 이동 (closeYear, closeWeek)
		function setOpenWithCondData(param) {
			if (!param) return;
			if (param.closeYear) vm.condData.closeYear = parseInt(param.closeYear, 10);
			if (param.closeWeek) vm.condData.closeWeek = parseInt(param.closeWeek, 10);
			queryWeeks(false, true);
		}

		function queryWeeks(selectCurrent, autoQuery) {
			HttpService('/chm/bulletinReport/queryWeeks', { closeYear: String(vm.condData.closeYear) }).then(function (response) {
				vm.weeks = response.data || [];
				var pick = null;
				if (selectCurrent) {
					var today = new Date(); today.setHours(0, 0, 0, 0);
					for (var j = 0; j < vm.weeks.length; j++) {
						var fr = new Date(vm.weeks[j].frDt), to = new Date(vm.weeks[j].toDt);
						if (fr <= today && today <= to) { pick = vm.weeks[j]; break; }
					}
				} else {
					for (var k = 0; k < vm.weeks.length; k++) if (vm.weeks[k].closeWeek === vm.condData.closeWeek) { pick = vm.weeks[k]; break; }
				}
				if (!pick && vm.weeks.length) pick = vm.weeks[vm.weeks.length - 1];
				vm.condData.closeWeek = pick ? pick.closeWeek : null;
				if (autoQuery && pick) query();
			});
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.closeWeek)) { alert('주차를 선택하세요.'); return; }
			var cond = angular.copy(vm.condData);
			cond.closeYear = String(cond.closeYear);
			HttpService('/chm/bulletinReport/query', cond).then(function (response) {
				vm.report = response.data || null;
				vm.flex.setData(vm.report ? vm.report.byType : []);
			});
		}

		//인쇄 : 미리보기 영역만 새 창에 복사해 인쇄
		function print() {
			var el = document.getElementById('bulletinPreview');
			if (!el) { alert('먼저 조회하세요.'); return; }
			var w = window.open('', '_blank', 'width=800,height=900');
			if (!w) { window.print(); return; }
			w.document.write('<html><head><title>주보 헌금 집계표</title>'
				+ '<style>body{font-family:"Malgun Gothic",sans-serif;font-size:12px;padding:20px}table{border-collapse:collapse;width:100%}th,td{border-bottom:1px solid #ddd;padding:4px 6px;text-align:left;vertical-align:top}th{white-space:nowrap}.center{text-align:center}.text-muted{color:#777}</style>'
				+ '</head><body>' + el.innerHTML + '</body></html>');
			w.document.close();
			w.focus();
			w.print();
		}

		//PDF
		function pdf() {
			// TODO: 리포트 서버(PDF) 연동 — 현재는 브라우저 인쇄 대화상자에서 'PDF로 저장' 사용
			alert('PDF 생성은 추후 리포트 서버 연동 예정입니다. [인쇄] → "PDF로 저장"을 이용하세요.');
			print();
		}

		//주보 담당자 메일
		function mail() {
			// TODO: 메일 발송 API 연동 (CHM_MSG_SEND CHANNEL_TP '40' 적재 → 발송)
			alert('주보 담당자 메일 발송은 추후 메일 API 연동 예정입니다.');
		}
	}
})();
