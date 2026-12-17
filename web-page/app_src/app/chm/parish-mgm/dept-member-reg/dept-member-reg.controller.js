/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 부서·기관 소속 관리 (교회 ERP)  ORG-05  REQ-ORG-F-005
 * 원본 : chm/parish-mgm/parish-reg (vm-tree + 우측 그리드). CHM_DEPT 트리 + CHM_DEPT_MEMBER(다대다) 편집
 * 저장 : 트리(treeData) + 소속 교인(memberData) 를 한 번에 /chm/deptMemberReg/save
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('DeptMemberRegController', DeptMemberRegController);

	DeptMemberRegController.$inject = ['HttpService'];

	function DeptMemberRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.treeData = [];
		vm.flexMem  = null;          // 소속 교인 그리드
		vm.yearList = [];
		vm.popupOptionCustCd = { chkCustTp: ['41'] };
		vm.tree = {
			columns: ['corpCd', 'chmDeptCd', 'chmDeptNm', 'prChmDeptCd', 'prChmDeptNm',
				'leaderCustCd', 'leaderCustNm', 'pastorEmpNo', 'pastorEmpNm', 'sortSeq', 'useYn', 'remarkTxt', 'memberCnt'],
			node: {
				id: 'chmDeptCd',
				name: 'chmDeptNm',
				parent: 'prChmDeptCd',
				parentName: 'prChmDeptNm',
				sort: 'sortSeq'
			},
			rootTitle: '부서·기관',
			vmRequired: ['chmDeptCd', 'chmDeptNm', 'useYn'],
			dataTransfer: assignLevels,
			selectNode: selectNode
		};
		//-------------------------------------------------------
		vm.initCond        = initCond;
		vm.query           = query;            // [조회] 트리
		vm.save            = save;             // [저장] 트리 + 소속
		vm.addRow          = addRow;           // 트리 + 버튼 (부서 추가)
		vm.deleteRow       = deleteRow;        // 트리 - 버튼
		vm.queryMember     = queryMember;      // 소속 교인 조회
		vm.addMemberRow    = addMemberRow;     // 소속 추가
		vm.deleteMemberRow = deleteMemberRow;  // 소속 삭제

		function initCond() {
			var y = new Date().getFullYear();
			vm.yearList = [];
			for (var i = y + 1; i >= y - 5; i--) vm.yearList.push(String(i));
			vm.condData = { baseYear: String(y), roleTp: '', useYn: vmerp.USE.Y, custNm: '' };
		}

		//[조회]
		function query() {
			if ((vm.tree.getSaveData && vm.tree.getSaveData()) || (vm.flexMem && vm.flexMem.hasChangeData())) {
				if (!confirm('수정중인 자료가 있습니다. 저장하지 않고 다시 조회하시겠습니까?')) return;
			}
			var cond = angular.copy(vm.condData);
			return vm.tree.query('/chm/deptMemberReg/query', cond).then(function (response) {
				vm.treeData = response.data || [];
				vm.flexMem.setData([]);
				return response;
			});
		}

		//트리 노드 선택 → 소속 교인
		function selectNode(node) {
			if (vm.flexMem && vm.flexMem.hasChangeData()) {
				if (!confirm('저장하지 않은 소속 정보가 있습니다. 다른 부서로 이동하시겠습니까?')) return;
			}
			queryMember(node);
		}

		function queryMember(node) {
			if (!vm.flexMem) return;
			node = node || (vm.tree.getCurrentNode && vm.tree.getCurrentNode());
			if (node && node.isNewNode) { vm.flexMem.setData([]); return; }
			var cond = angular.copy(vm.condData);
			cond.chmDeptCd = node && node.chmDeptCd !== '_root_' ? node.chmDeptCd : '';
			vm.flexMem.query('/chm/deptMemberReg/queryMember', cond).then(function (response) {
				vm.flexMem.setData(response.data || []);
			});
		}

		//트리 노드 추가 : 선택 노드 하위
		function addRow() {
			var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
			if (!cur) { alert('상위 부서(또는 루트)를 선택하세요.'); return; }
			vm.tree.addNode({
				corpCd: vmerp.corpCd(),
				chmDeptCd: '',
				chmDeptNm: '',
				sortSeq: 0,
				useYn: vmerp.USE.Y,
				memberCnt: 0
			});
		}

		//트리 노드 삭제
		function deleteRow() {
			var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
			if (!cur || cur.chmDeptCd === '_root_') { alert('삭제할 부서를 선택하세요.'); return; }
			if (cur.nodes && cur.nodes.length) { alert('하위 부서가 있는 부서는 삭제할 수 없습니다.'); return; }
			if (cur.memberCnt > 0) { alert('소속 교인이 있는 부서는 삭제할 수 없습니다. 소속을 먼저 정리하세요.'); return; }
			vm.tree.deleteNode();
		}

		//소속 추가 : 현재 선택 부서로
		function addMemberRow() {
			var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
			if (!cur || cur.chmDeptCd === '_root_' || vmerp.isEmpty(cur.chmDeptCd)) { alert('소속을 추가할 부서를 트리에서 선택하세요.'); return; }
			if (cur.isNewNode) { alert('새 부서는 먼저 저장한 뒤 소속을 추가하세요.'); return; }
			vm.flexMem.addRow({
				corpCd: vmerp.corpCd(),
				chmDeptCd: cur.chmDeptCd,
				chmDeptNm: cur.chmDeptNm,
				roleTp: '90',            // 대원 (CHM018)
				frDt: new Date(parseInt(vm.condData.baseYear, 10), 0, 1)
			});
		}

		function deleteMemberRow() {
			vm.flexMem.deleteRow();
		}

		//[저장] 트리 + 소속
		function save() {
			var treeData = vm.tree.getSaveData();
			var memberData = vm.flexMem.getSaveData();
			if (!treeData && !memberData) { alert('저장할 자료가 없습니다.'); return; }

			if (treeData) {
				var rows = [].concat(treeData.add || [], treeData.edit || []);
				var regex = /^[A-Za-z0-9_-]+$/;
				for (var i = 0; i < rows.length; i++) {
					if (!regex.test(rows[i].chmDeptCd || '')) { alert('부서코드는 영문·숫자만 입력 가능합니다. [' + rows[i].chmDeptNm + ']'); return; }
				}
			}
			if (memberData) {
				if (!vm.flexMem.vmValidate(memberData)) return;
				var mrows = [].concat(memberData.add || [], memberData.edit || []);
				for (var j = 0; j < mrows.length; j++) {
					var r = mrows[j];
					if (r.toDt && r.frDt && new Date(r.toDt) < new Date(r.frDt)) { alert('종료일은 시작일 이후여야 합니다. [' + r.custCd + ']'); return; }
					if (vmerp.isEmpty(r.orgFrDt)) r.orgFrDt = r.frDt;
				}
			}
			if (!confirm('저장 하시겠습니까?')) return;
			HttpService('/chm/deptMemberReg/save', { treeData: treeData, memberData: memberData }).then(function () {
				alert('저장 완료 되었습니다.');
				var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
				var curCd = cur ? cur.chmDeptCd : null;
				query().then(function () {
					if (curCd && vm.tree.selectNodeById) vm.tree.selectNodeById(curCd);
					else queryMember();
				});
			});
		}

		//트리 레벨 보정 (parish-reg.assignLevels)
		function assignLevels(rows) {
			var byCode = {};
			for (var i = 0; i < rows.length; i++) byCode[rows[i].chmDeptCd] = rows[i];
			for (var j = 0; j < rows.length; j++) levelOf(rows[j], {});
			function levelOf(row, visited) {
				if (row.lv) return row.lv;
				if (visited[row.chmDeptCd]) { row.lv = 1; return 1; }
				visited[row.chmDeptCd] = true;
				var p = row.prChmDeptCd ? byCode[row.prChmDeptCd] : null;
				row.lv = p ? levelOf(p, visited) + 1 : 1;
				return row.lv;
			}
			return rows;
		}
	}
})();
