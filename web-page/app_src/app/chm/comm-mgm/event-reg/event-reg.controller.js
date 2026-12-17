/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 교회 행사·일정 관리 (교회 ERP)  COM-05  REQ-COM-F-005
 * 좌측 ng-repeat 월 달력(7열) + 우측 일정 폼(hidden vm-grid + vm-grid-form-id) + 하단 이번 주 일정. CHM_EVENT CRUD.
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('EventRegController', EventRegController);

	EventRegController.$inject = ['HttpService'];

	function EventRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flex      = null;   // 일정 (hidden, 폼 바인딩)
		vm.flexWeek  = null;   // 이번 주 일정
		vm.weeks     = [];     // 달력 [[{day, dateStr, inMonth, isToday, events[]} x7] ...]
		vm.calTitle  = '';
		vm.selectedDate = '';
		vm.deptComboData = null;
		//-------------------------------------------------------
		vm.initCond   = initCond;
		vm.query      = query;       // [조회]
		vm.addRow     = addRow;      // [추가]
		vm.deleteRow  = deleteRow;   // [삭제]
		vm.save       = save;        // [저장]
		vm.moveMonth  = moveMonth;
		vm.clickDay   = clickDay;
		vm.clickEvent = clickEvent;
		vm.printBulletin = printBulletin;
		vm.shareMobile   = shareMobile;

		vm.flexInitialized = function (sender) {
			// 폼에서 일자·제목 수정 시 달력 즉시 반영
			sender.cellEditEnded.addHandler(function () { buildCalendar(); });
			sender.collectionView.collectionChanged.addHandler(function () { buildCalendar(); });
		};

		function initCond() {
			vm.condData = { baseYm: vmerp.getDay(), eventTp: '', chmDeptCd: '', mobileOnlyYn: '0' };
			if (!vm.deptComboData) {
				HttpService('/chm/eventReg/queryDepts', {}).then(function (response) {
					vm.deptComboData = response.data || [];
				});
			}
		}

		//[조회] : 해당 월 일정 → hidden 그리드 + 달력, 이번 주 일정
		function query() {
			if (vmerp.isEmpty(vm.condData.baseYm)) { alert('조회 월을 선택하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 일정이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			cond.baseYm = ym();
			vm.flex.query('/chm/eventReg/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
				vm.selectedDate = '';
				buildCalendar();
			});
			vm.flexWeek.query('/chm/eventReg/queryWeek', {}).then(function (response) {
				vm.flexWeek.setData(response.data || []);
			});
		}

		function ym() {
			return String(vm.condData.baseYm || '').replace(/[^0-9]/g, '').substring(0, 6);
		}

		//월 이동
		function moveMonth(diff) {
			var s = ym();
			if (s.length < 6) s = vmerp.getDay().substring(0, 6);
			var d = new Date(parseInt(s.substring(0, 4), 10), parseInt(s.substring(4, 6), 10) - 1 + diff, 1);
			var m = d.getMonth() + 1;
			vm.condData.baseYm = d.getFullYear() + (m < 10 ? '0' + m : '' + m) + '01';
			query();
		}

		//달력 구성 : hidden 그리드의 현재 데이터 기준
		function buildCalendar() {
			var s = ym();
			if (s.length < 6) { vm.weeks = []; return; }
			var year = parseInt(s.substring(0, 4), 10), month = parseInt(s.substring(4, 6), 10) - 1;
			vm.calTitle = year + '년 ' + (month + 1) + '월';
			var first = new Date(year, month, 1);
			var start = new Date(year, month, 1 - first.getDay());
			var today = fmtDate(new Date());
			var byDate = {};
			var items = vm.flex && vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			for (var i = 0; i < items.length; i++) {
				var key = fmtDate(items[i].eventDt);
				if (!key) continue;
				(byDate[key] = byDate[key] || []).push(items[i]);
			}
			var weeks = [];
			var cur = new Date(start.getTime());
			for (var w = 0; w < 6; w++) {
				var week = [];
				for (var d = 0; d < 7; d++) {
					var ds = fmtDate(cur);
					week.push({
						day: cur.getDate(),
						dateStr: ds,
						date: new Date(cur.getTime()),
						inMonth: cur.getMonth() === month,
						isToday: ds === today,
						events: (byDate[ds] || []).slice(0).sort(function (a, b) { return (a.frTime || '') < (b.frTime || '') ? -1 : 1; })
					});
					cur.setDate(cur.getDate() + 1);
				}
				weeks.push(week);
				if (cur.getMonth() !== month && w >= 3) break;
			}
			vm.weeks = weeks;
		}

		//날짜 클릭 : 일정이 있으면 첫 일정 선택, 없으면 해당 일자로 신규 준비
		function clickDay(d) {
			vm.selectedDate = d.dateStr;
			if (d.events.length) {
				selectEvent(d.events[0]);
			} else {
				addRow(d.date);
			}
		}

		//일정 제목 클릭 : 폼 바인딩
		function clickEvent(e, $event) {
			if ($event) $event.stopPropagation();
			vm.selectedDate = fmtDate(e.eventDt);
			selectEvent(e);
		}

		function selectEvent(item) {
			var cv = vm.flex.collectionView;
			if (!cv) return;
			cv.moveCurrentTo(item);
			var idx = cv.items.indexOf(item);
			if (idx >= 0) vm.flex.select(idx, 0);
		}

		//[추가]
		function addRow(date) {
			var d = date || (vm.selectedDate ? vmerp.toDate(vm.selectedDate) : vmerp.getDate());
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				eventDt: d,
				eventTp: '20',
				titleTxt: '',
				frTime: '',
				toTime: '',
				mobileYn: '1',
				bulletinYn: '1',
				alarmYn: '0'
			});
			vm.selectedDate = fmtDate(d);
			buildCalendar();
		}

		//[삭제] : 그리드에서 제거 → 저장 시 반영
		function deleteRow() {
			var ci = vm.flex.collectionView ? vm.flex.collectionView.currentItem : null;
			if (!ci) { alert('삭제할 일정을 선택하세요.'); return; }
			if (!confirm('[' + (ci.titleTxt || '제목 없음') + '] 일정을 삭제하시겠습니까? (저장 시 반영)')) return;
			vm.flex.deleteRow();
			buildCalendar();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				if (!vmerp.isEmpty(r.frTime) && !/^\d{2}:\d{2}$/.test(r.frTime)) { alert('시작 시각은 HH:MM 형식으로 입력하세요. [' + r.titleTxt + ']'); return; }
				if (!vmerp.isEmpty(r.toTime) && !/^\d{2}:\d{2}$/.test(r.toTime)) { alert('종료 시각은 HH:MM 형식으로 입력하세요. [' + r.titleTxt + ']'); return; }
			}
			if (!confirm('저장 하시겠습니까?')) return;
			HttpService('/chm/eventReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//주보 일정 출력 : 주보 게재 일정만 인쇄
		function printBulletin() {
			var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
			var rows = [];
			for (var i = 0; i < items.length; i++) {
				if (items[i].bulletinYn === '1') rows.push(items[i]);
			}
			if (!rows.length) { alert('주보 게재 일정이 없습니다.'); return; }
			rows.sort(function (a, b) { return fmtDate(a.eventDt) + (a.frTime || '') < fmtDate(b.eventDt) + (b.frTime || '') ? -1 : 1; });
			var html = '<html><head><meta charset="utf-8"><title>주보 일정</title><style>body{font-family:sans-serif;font-size:13px}table{border-collapse:collapse;width:100%}td,th{border:1px solid #999;padding:4px 6px}</style></head><body>';
			html += '<h3>' + vm.calTitle + ' 교회 일정</h3><table><tr><th>일자</th><th>시각</th><th>제목</th><th>구분</th><th>장소</th></tr>';
			for (var j = 0; j < rows.length; j++) {
				html += '<tr><td>' + fmtDate(rows[j].eventDt) + '</td><td>' + (rows[j].frTime || '') + '</td><td>' + esc(rows[j].titleTxt) + '</td><td>' + esc(rows[j].eventTpNm) + '</td><td>' + esc(rows[j].placeTxt) + '</td></tr>';
			}
			html += '</table></body></html>';
			var w = window.open('', '_blank');
			w.document.write(html);
			w.document.close();
			w.focus();
			w.print();
		}

		//모바일 공유
		function shareMobile() {
			// TODO: 모바일 페이지 공개 API(MOBILE_YN='1' 일정 노출) 연동 후 공유 링크 생성
			alert('모바일 공유는 교인 모바일 페이지 연동 후 제공됩니다. (모바일 공유 체크 일정이 노출됩니다)');
		}

		function esc(s) {
			return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
		}

		//Date|string → yyyy-MM-dd
		function fmtDate(d) {
			if (!d) return '';
			if (angular.isString(d)) {
				var s = d.replace(/[^0-9]/g, '');
				return s.length >= 8 ? s.substr(0, 4) + '-' + s.substr(4, 2) + '-' + s.substr(6, 2) : '';
			}
			if (!angular.isDate(d)) return '';
			var m = d.getMonth() + 1, day = d.getDate();
			return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
		}
	}
})();
