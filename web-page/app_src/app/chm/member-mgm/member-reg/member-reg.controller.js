/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: bizbee 교회ERP
 * Date : 2026.12.17
 * ProgramName : 교인 등록 (교회 ERP)  REQ-MBR-F-001/002/003/005/007
 * 원본 : fim/spns-mgm/sponsor-reg (후원자등록) + relation-reg 의 채번·주민번호 처리
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('MemberRegController', MemberRegController);

	MemberRegController.$inject = ['HttpService', 'ContentsService'];

	function MemberRegController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;   // 조회조건
		vm.flex     = null;   // 교인 폼 바인딩 hidden 그리드
		vm.flexFam  = null;   // 가족(세대) 그리드 (조회)
		vm.flexPos  = null;   // 직분 이력 그리드
		//-------------------------------------------------------
		vm.initCond   = initCond;   // 조회조건 초기화
		vm.query      = query;      // [조회]
		vm.addRow     = addRow;     // [추가]
		vm.save       = save;       // [저장]
		vm.deleteRow  = deleteRow;  // [삭제] : 저장 전 신규만
		//-------------------------------------------------------
		vm.setOpenWithCondData = setOpenWithCondData; // url 이동 후 조회
		vm.openMemberSearch    = openMemberSearch;    // 교인조회 바로가기 (후원자조회 재사용)
		vm.autoGetCustCd       = autoGetCustCd;       // 자동채번
		vm.removeSpaceCustCd   = removeSpaceCustCd;
		vm.setInfo             = setInfo;             // 주민번호 → 성별·생년월일
		vm.bizregNoTpComboFilter = bizregNoTpComboFilter;
		vm.searchAddr          = searchAddr;          // 우편번호
		vm.changeMemberSt      = changeMemberSt;      // 교인상태 변경 → 탈퇴 항목
		vm.isDropOut           = isDropOut;
		vm.convertToMember     = convertToMember;     // 새가족 → 정식교인 전환 (REQ-MBR-F-006)
		vm.addPosRow           = addPosRow;           // 직분 이력 추가
		vm.deletePosRow        = deletePosRow;        // 직분 이력 삭제

		//그리드 기본설정
		vm.flexInitialized = function (sender, event) {
			bizregNoTpComboFilter();
		};
		vm.flexPosInitialized = function (sender, event) {
			// 임명 등록 시 이전 직분(종료일 없음)의 종료일을 임명일 전날로 자동 채움
			sender.cellEditEnded.addHandler(function (s, e) {
				if (e.cancel) return;
				var binding = s.columns[e.col].binding;
				var ci = s.collectionView.currentItem;
				if (!ci || binding !== 'frDt' || !ci.frDt) return;
				var items = s.collectionView.items;
				for (var i = 0; i < items.length; i++) {
					var it = items[i];
					if (it === ci || it.toDt) continue;
					if (s.collectionView.itemsAdded.indexOf(it) >= 0) continue;
					if (confirm('이전 직분 [' + it.positionCd + ']의 종료일을 임명일 전날로 처리할까요?')) {
						s.collectionView.editItem(it);
						var d = new Date(ci.frDt); d.setDate(d.getDate() - 1);
						it.toDt = d;
						it.currentYn = '0';
						s.collectionView.commitEdit();
					}
				}
			});
		};

		//[초기화]
		function initCond() {
			vm.condData = getInitCondData();
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.custCd)) {
				alert('교인코드를 입력하세요.');
				return;
			}
			vm.flex.query('/chm/memberReg/query', vm.condData)
				.then(function (response) {
					if (response.data) {
						vm.flex.setData(response.data);
						queryFamily();
						queryPosition();
					} else {
						alert('교인코드가 존재하지 않습니다. 후원자로만 등록된 경우 교회정보 탭을 채우고 저장하면 교인으로 전환됩니다.');
						vm.flexFam.setData([]);
						vm.flexPos.setData([]);
					}
				});
		}

		function queryFamily() {
			vm.flexFam.query('/chm/memberReg/queryFamily', { custCd: vm.condData.custCd })
				.then(function (response) {
					vm.flexFam.setData(response.data || []);
				});
		}

		function queryPosition() {
			vm.flexPos.query('/chm/memberReg/queryPosition', { custCd: vm.condData.custCd })
				.then(function (response) {
					vm.flexPos.setData(response.data || []);
				});
		}

		//url로 메뉴이동 후 실행
		function setOpenWithCondData(param) {
			if (param) {
				angular.extend(vm.condData, param);
				if (param.custCd) {
					if (vm.flex.hasChangeData()) {
						if (confirm('수정중인 데이터가 있습니다. 계속 조회하시겠습니까?')) query();
					} else {
						query();
					}
				}
			}
		}

		//교인조회 바로가기 : 후원자조회 화면 재사용 (교인 전용 조회 화면은 2차)
		function openMemberSearch() {
			ContentsService.openWithUrl('app/fim/spns-mgm/sponsor-search/sponsor-search.html');
		}

		//[추가]
		function addRow() {
			if (vm.flex.rows.length && vm.flex.hasChangeData()) {
				if (!confirm('작성중인 자료를 저장하지 않고 신규 추가하시겠습니까?')) return;
			}
			vm.flex.clearData();
			vm.flexFam.setData([]);
			vm.flexPos.setData([]);
			vm.condData.custCd = '';
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				bizregNoTp: '1',          // 주민등록번호
				sponsorTp: '17',          // 후원자구분-교인
				unsignedYn: '0',
				fundRaiserTp: '10',
				donationPartyTp: '41',    // 기부금단체구분-종교단체
				sponsorYn: '1',
				volunteerYn: '0',
				dropOutYn: '0',
				regDt: vmerp.getDate(),
				entryDt: vmerp.getDate(),
				memberSt: '10',           // 새가족
				newcomerStep: '10',
				headYn: '1',
				familyRelTp: '10',
				recvAgreeYn: '1',
				adAgreeYn: '0'
			});
		}

		//교인코드 자동채번 (거래처코드 채번 공유)
		function autoGetCustCd() {
			var ci = vm.flex.collectionView.currentItem;
			HttpService('/chm/memberReg/getNewCustCd', { corpCd: vmerp.corpCd() })
				.then(function (response) {
					var custCd = response.data;
					if (vmerp.isEmpty(custCd)) {
						alert('자동채번에 실패했습니다. 다시 시도해주세요.');
						return false;
					}
					vm.flex.collectionView.editItem(ci);
					ci.custCd = custCd;
					if (vmerp.isEmpty(ci.familyId)) ci.familyId = custCd;  // 세대주 기본값 = 본인
					vm.flex.collectionView.commitEdit();
				});
		}

		function removeSpaceCustCd() {
			if (vm.flexFormData && vm.flexFormData.custCd) {
				vm.flexFormData.custCd = vm.flexFormData.custCd.replace(/\s/g, '');
			}
		}

		//사용가능한 사업자번호 구분 : 주민등록번호, 외국인등록번호만
		function bizregNoTpComboFilter() {
			var d = vm.bizregNoTpComboData;
			if (!d || d.length < 4) return;
			d.splice(0, 1);
			d.splice(2, 1);
		}

		//주민등록번호 입력시 성별·생년월일 자동입력 (relation-reg.setInfo 확장)
		function setInfo(bizregNo) {
			var ci = vm.flex.collectionView.currentItem;
			if (!ci || vmerp.isEmpty(bizregNo) || bizregNo.length != 13) return;
			var g = bizregNo.substr(6, 1);
			var sexTp2 = '';
			if (ci.bizregNoTp == '1') {
				sexTp2 = (g == '1' || g == '3') ? '10' : (g == '2' || g == '4') ? '20' : '';
			} else if (ci.bizregNoTp == '2') {
				sexTp2 = (g == '5' || g == '7') ? '10' : (g == '6' || g == '8') ? '20' : '';
			}
			var yy = bizregNo.substr(0, 2), mm = bizregNo.substr(2, 2), dd = bizregNo.substr(4, 2);
			var century = (g == '1' || g == '2' || g == '5' || g == '6') ? '19' : '20';
			vm.flex.collectionView.editItem(ci);
			vm.flexFormData.sexTp2 = sexTp2;
			if (vmerp.isEmpty(vm.flexFormData.birthDt)) {
				vm.flexFormData.birthDt = new Date(parseInt(century + yy, 10), parseInt(mm, 10) - 1, parseInt(dd, 10));
			}
			vm.flex.collectionView.commitEdit();
		}

		//우편번호 검색 (sponsor-reg.openDaumPost 복사)
		function searchAddr() {
			var ci = vm.flex.collectionView.currentItem;
			if (!ci) { alert("교인을 먼저 추가하거나 조회하세요."); return; }
			new daum.Postcode({
				oncomplete: function (data) {
					var fullAddr = data.userSelectedType === "R" ? data.roadAddress : data.jibunAddress;
					if (data.userSelectedType === "R") {
						var extraAddr = "";
						if (data.bname !== "") extraAddr += data.bname;
						if (data.buildingName !== "") extraAddr += (extraAddr !== "" ? ", " + data.buildingName : data.buildingName);
						fullAddr += (extraAddr !== "" ? " (" + extraAddr + ")" : "");
					}
					vm.flex.collectionView.editItem(ci);
					ci.hoPostNo = data.zonecode;
					ci.hoAddrH = fullAddr;
					vm.flex.collectionView.commitEdit();
					vm.flex.refresh();
				}
			}).open({ popupName: "postcodePopup" });
		}

		//교인상태 → 탈퇴 항목 제어 (30 이명, 40 별세, 50 탈퇴)
		function isDropOut() {
			var st = vm.flexFormData && vm.flexFormData.memberSt;
			return st == '30' || st == '40' || st == '50';
		}
		function changeMemberSt() {
			if (!vm.flexFormData) return;
			if (isDropOut()) {
				if (vmerp.isEmpty(vm.flexFormData.dropOutDt)) vm.flexFormData.dropOutDt = vmerp.getDate();
				if (vmerp.isEmpty(vm.flexFormData.dropOutTp)) {
					vm.flexFormData.dropOutTp = vm.flexFormData.memberSt == '30' ? '10' : vm.flexFormData.memberSt == '40' ? '20' : '30';
				}
				vm.flexFormData.dropOutYn = '1';
				vm.flexFormData.recvAgreeYn = '0';   // 알림 대상 제외
			} else {
				vm.flexFormData.dropOutYn = '0';
				vm.flexFormData.dropOutDt = null;
				vm.flexFormData.dropOutTp = null;
			}
		}

		//새가족 → 정식교인 전환
		function convertToMember() {
			if (!confirm('정식교인으로 전환하시겠습니까? (새가족 단계는 4단계 수료로 기록됩니다)')) return;
			var ci = vm.flex.collectionView.currentItem;
			vm.flex.collectionView.editItem(ci);
			vm.flexFormData.memberSt = '20';
			vm.flexFormData.newcomerStep = '40';
			vm.flex.collectionView.commitEdit();
		}

		//직분 이력 추가
		function addPosRow() {
			var ci = vm.flex.collectionView.currentItem;
			if (!ci || vmerp.isEmpty(ci.custCd)) {
				alert('교인을 먼저 조회하거나 교인코드를 채번하세요.');
				return;
			}
			vm.flexPos.addRow({
				corpCd: vmerp.corpCd(),
				custCd: ci.custCd,
				positionCd: ci.positionCd || '',
				appointTp: '20',
				frDt: vmerp.getDate(),
				currentYn: '1'
			});
		}
		function deletePosRow() {
			vm.flexPos.deleteRow();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			var flexPosData = vm.flexPos.getSaveData();
			var ci = vm.flex.collectionView.currentItem;

			if (!flexFormData && !flexPosData) {
				alert('저장할 자료가 없습니다.');
				return;
			}
			if (flexFormData) {
				flexFormData.firmNm = flexFormData.custNm;
				if (!vm.flex.vmValidate(flexFormData)) return;
				if (!canSave(ci)) return;
			}
			if (flexPosData && !vm.flexPos.vmValidate(flexPosData)) return;

			var saveData = { flexFormData: flexFormData, flexPosData: flexPosData };
			if (confirm('저장 하시겠습니까?')) {
				HttpService('/chm/memberReg/save', saveData)
					.then(function (response) {
						alert('저장 완료 되었습니다.');
						vm.condData.custCd = ci ? ci.custCd : vm.condData.custCd;
						query();
					});
			}
		}

		//[저장] 조건 (relation-reg.canSave)
		function canSave(ci) {
			if (!ci) return true;
			var regex = /^[A-Za-z0-9]+$/;
			if (!regex.test(ci.custCd)) {
				alert('교인코드는 영어와 숫자만 입력 가능합니다.');
				return false;
			}
			if (vmerp.isEmpty(ci.hoMobilNo)) {
				alert('휴대폰 번호는 필수입니다. (알림톡·영수증 발송 기준)');
				return false;
			}
			if (vmerp.isEmpty(ci.bizregNo)) return true;
			if (ci.bizregNoTp == '1') {
				if (vmerp.checkLocalJumin(ci.bizregNo, '', '', '', 'noAlert') == 'c') {
					return confirm('주민등록번호가 유효하지 않습니다.\n오류를 무시하고 진행하시겠습니까?');
				}
				return vmerp.checkLocalJumin(ci.bizregNo, '주민등록번호', ci.bizregNo, '') != 'f';
			} else if (ci.bizregNoTp == '2') {
				if (vmerp.checkForeignJumin(ci.bizregNo, '', '', '', 'noAlert') == 'c') {
					return confirm('외국인등록번호가 유효하지 않습니다.\n오류를 무시하고 진행하시겠습니까?');
				}
				return vmerp.checkForeignJumin(ci.bizregNo, '외국인등록번호', ci.bizregNo, '') != 'f';
			}
			return true;
		}

		//[삭제] : 저장되지 않은 신규만. 저장된 교인은 교인상태로 처리
		function deleteRow() {
			var cv = vm.flex.collectionView;
			var ci = cv.currentItem;
			if (!ci) return;
			if (cv.itemsAdded.indexOf(ci) < 0) {
				alert('저장된 교인은 삭제할 수 없습니다. 교인상태를 이명·별세·탈퇴로 변경하세요.');
				return;
			}
			vm.flex.deleteRow();
			vm.condData.custCd = '';
		}

		//초기조회조건
		function getInitCondData() {
			return { custCd: '' };
		}
	}
})();
