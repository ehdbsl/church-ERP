/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: bizbee 교회ERP
 * Date : 2026.12.17
 * ProgramName : 교구·구역·셀 편성 (교회 ERP)  REQ-ORG-F-001
 * 원본 : basic/class-mgm/classification-hierarchy-reg (vm-tree) + 우측 교인 그리드 일괄 이동
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('ParishRegController', ParishRegController);

	ParishRegController.$inject = ['HttpService'];

	function ParishRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.treeData = [];
		vm.flexMem  = null;          // 소속 교인 그리드
		vm.moveTo   = { parishCd: '' };
		vm.parishComboData = null;
		vm.tree = {
			columns: ['corpCd', 'parishCd', 'parishNm', 'prParishCd', 'prParishNm', 'parishLv',
				'leaderCustCd', 'leaderCustNm', 'pastorEmpNo', 'pastorEmpNm', 'sortSeq', 'useYn', 'remarkTxt', 'memberCnt'],
			node: {
				id: 'parishCd',
				name: 'parishNm',
				parent: 'prParishCd',
				parentName: 'prParishNm',
				sort: 'sortSeq'
			},
			rootTitle: '교회',
			vmRequired: ['parishCd', 'parishNm', 'useYn'],
			dataTransfer: assignLevels,
			selectNode: selectNode
		};
		//-------------------------------------------------------
		vm.initCond    = initCond;
		vm.query       = query;        // [조회] 트리
		vm.save        = save;         // [저장] 트리
		vm.addRow      = addRow;       // 트리 + 버튼
		vm.deleteRow   = deleteRow;    // 트리 - 버튼
		vm.queryMember = queryMember;  // 소속 교인 조회
		vm.moveMember  = moveMember;   // 선택 교인 일괄 이동

		function initCond() {
			vm.condData = { useYn: vmerp.USE.Y, custNm: '', unassignedYn: '0' };
		}

		//[조회]
		function query() {
			if (vm.tree.getSaveData && vm.tree.getSaveData()) {
				if (!confirm('수정중인 교구 정보가 있습니다. 저장하지 않고 다시 조회하시겠습니까?')) return;
			}
			var cond = angular.copy(vm.condData);
			return vm.tree.query('/chm/parishReg/query', cond).then(function (response) {
				vm.treeData = response.data || [];
				vm.flexMem.setData([]);
				return response;
			});
		}

		//트리 노드 선택 → 소속 교인
		function selectNode(node) {
			queryMember(node);
		}

		function queryMember(node) {
			if (!vm.flexMem) return;
			node = node || (vm.tree.getCurrentNode && vm.tree.getCurrentNode());
			var cond = {
				parishCd: node && node.parishCd !== '_root_' ? node.parishCd : '',
				custNm: vm.condData.custNm,
				unassignedYn: vm.condData.unassignedYn
			};
			if (node && node.isNewNode) { vm.flexMem.setData([]); return; }
			vm.flexMem.query('/chm/parishReg/queryMember', cond).then(function (response) {
				vm.flexMem.setData(response.data || []);
			});
		}

		//트리 노드 추가 : 선택 노드 하위
		function addRow() {
			var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
			if (!cur) { alert('상위 교구(또는 교회 루트)를 선택하세요.'); return; }
			var lv = cur.parishCd === '_root_' ? 1 : (parseInt(cur.parishLv, 10) || 0) + 1;
			if (lv > 4) { alert('교구·구역·셀·소그룹 4단계까지 등록할 수 있습니다.'); return; }
			vm.tree.addNode({
				corpCd: vmerp.corpCd(),
				parishCd: '',
				parishNm: '',
				parishLv: String(lv),
				useYn: vmerp.USE.Y,
				memberCnt: 0
			});
		}

		//트리 노드 삭제 : 하위·소속 교인은 서버에서 검증
		function deleteRow() {
			var cur = vm.tree.getCurrentNode && vm.tree.getCurrentNode();
			if (!cur || cur.parishCd === '_root_') { alert('삭제할 교구를 선택하세요.'); return; }
			if (cur.nodes && cur.nodes.length) { alert('하위 구역·셀이 있는 교구는 삭제할 수 없습니다.'); return; }
			if (cur.memberCnt > 0) { alert('소속 교인이 있는 교구는 삭제할 수 없습니다. 교인을 먼저 이동하세요.'); return; }
			vm.tree.deleteNode();
		}

		//[저장]
		function save() {
			var saveData = vm.tree.getSaveData();
			if (!saveData) { alert('저장할 자료가 없습니다.'); return; }
			var rows = [].concat(saveData.add || [], saveData.edit || []);
			var regex = /^[A-Za-z0-9_]+$/;
			for (var i = 0; i < rows.length; i++) {
				if (!regex.test(rows[i].parishCd || '')) { alert('교구코드는 영문·숫자만 입력 가능합니다. [' + rows[i].parishNm + ']'); return; }
			}
			if (!confirm('저장 하시겠습니까?')) return;
			return vm.tree.save('/chm/parishReg/save').then(function () {
				alert('저장 완료 되었습니다.');
				vm.parishComboData = null;  // 이동 콤보 재조회
				query();
			});
		}

		//선택 교인 일괄 이동
		function moveMember() {
			var items = vm.flexMem.collectionView ? vm.flexMem.collectionView.sourceCollection : [];
			var custCdList = [];
			for (var i = 0; i < items.length; i++) {
				if (items[i].chk === true || items[i].chk === '1') custCdList.push(items[i].custCd);
			}
			if (!custCdList.length) { alert('이동할 교인을 선택하세요.'); return; }
			if (vmerp.isEmpty(vm.moveTo.parishCd)) { alert('이동할 교구·구역·셀을 선택하세요.'); return; }
			if (!confirm(custCdList.length + '명을 선택한 교구로 이동하시겠습니까?')) return;
			HttpService('/chm/parishReg/moveMember', { toParishCd: vm.moveTo.parishCd, custCdList: custCdList })
				.then(function (response) {
					alert(response.data + '명 이동 완료.');
					query().then(function () { queryMember(); });
				});
		}

		//트리 레벨 보정 (classification-hierarchy-reg.assignLevels)
		function assignLevels(rows) {
			var byCode = {};
			for (var i = 0; i < rows.length; i++) byCode[rows[i].parishCd] = rows[i];
			for (var j = 0; j < rows.length; j++) levelOf(rows[j], {});
			function levelOf(row, visited) {
				if (row.lv) return row.lv;
				if (visited[row.parishCd]) { row.lv = 1; return 1; }
				visited[row.parishCd] = true;
				var p = row.prParishCd ? byCode[row.prParishCd] : null;
				row.lv = p ? levelOf(p, visited) + 1 : 1;
				return row.lv;
			}
			return rows;
		}
	}
})();
