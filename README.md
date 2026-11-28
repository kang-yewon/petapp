# ClayPet 3D — AR 반려동물 스캔 · 동물별 전용 미니 룸 · 스마트 화면 오버레이 앱 (Android)

실제 반려동물(강아지, 고양이, 도마뱀)을 카메라로 스캔해 **부드러운 무광 클레이·아트토이 질감(Minimalist Smooth Matte Clay 3D)** 과 **작은 까만 구슬 눈(Glossy Bead Eyes)** 을 가진 미니멀 3D 캐릭터로 생성하고, 앱 안에서는 **동물별 전용 미니 룸(개별 방)** 에서 키우며, 원할 때만 안드로이드 화면 위에 **아담한 크기(앱 아이콘 1~1.2개 사이즈)** 로 꺼내 놓는 안드로이드 네이티브 앱입니다.

---

## 📦 APK 다운로드 방법

본 저장소의 **GitHub Actions**가 코드를 푸시할 때마다 자동으로 안드로이드 APK(`ClayPet-AR-Overlay-debug.apk`)를 빌드합니다.

1. **[Releases 탭](https://github.com/kang-yewon/petapp/releases)** 에서 최신 릴리스의 `ClayPet-AR-Overlay-debug.apk` 파일을 다운로드하거나,
2. **[Actions 탭](https://github.com/kang-yewon/petapp/actions)** 의 최신 워크플로우 실행 결과 하단 **Artifacts** (`ClayPet-AR-Overlay-APK`)에서 다운로드할 수 있습니다.

---

## ✨ 구현된 최종 기획안 핵심 기능

1. **미니멀 매트 클레이 3D 엔진 & 동물별 고유 리깅 (`ClayPet3DCanvas.kt`)**
   - 블록(Voxel) 형태가 아닌 부드러운 무광 클레이 3D 셰이딩 + 작은 검은 구슬 눈(오드아이 지원).
   - **강아지 (`Dog Rig`)**: 총총거리는 4족 보행, 덮힌 귀/선 귀 움직임, 터치 시 머리를 좌우로 흔들며 하트 파티클 생성, 길게 누르면 목덜미가 들려 네 발이 축 늘어진 채 드래그 이동.
   - **고양이 (`Cat Rig`)**: 유연한 보행, **앞발을 들어 핥는 그루밍(Grooming)**, 곡선형 꼬리, 길게 누르면 목덜미가 들려 몸이 길게 대롱대롱 매달린 채 이동.
   - **도마뱀 (`Gecko Rig`)**: 강아지·고양이와 완전히 분리된 **S자 파충류 보행(Lateral Undulation)**, 화면 가장자리(베젤) 타기, **분홍색 혀를 날름거리며 자기 눈알(안구)을 핥는 모션**.
2. **AI 3D 카메라 스캔 & 디테일 커스터마이저 (`ScanCustomizerScreen.kt`)**
   - Step 1: 3D 와이어프레임 메쉬 스캔 뷰파인더.
   - Step 2: 3D 회전 턴테이블 위에서 **귀·꼬리 형태(`Ears & Tail`)**, **무늬 점 브러시 & 오드아이(`Pattern & Eyes`)**, **성격 태그(`활발함 / Active`, `얌전함 / Calm`, `호기심 / Curious`)** 미세 조정.
3. **강아지·고양이·도마뱀 각각의 전용 미니 룸 (`IsometricMiniRoomView.kt`, `MiniRoomHubScreen.kt`)**
   - **Dog Room**: 원목 마루 테마 + 도넛 강아지 방석(`Cushion`), 뼈다귀 액자(`Frame`), 사료·물그릇(`Bowl`), 개껌 & 미니 공(`Toy`).
   - **Cat Room**: 크림·살구 카펫 테마 + 다단 캣타워·스크래처(`Tower`), 원형 쿠션(`Cushion`), 발바닥 액자(`Frame`), 파스텔 털실 뭉치(`Yarn`).
   - **Gecko Vivarium**: 샌드·테라코타 비바리움 테마 + 일광욕 온열 바위(`Stone`), 등반용 유목(`Branch`), 은신처 동굴(`Cave`), 다육식물 & 보태니컬 액자(`Plant`).
4. **안드로이드 스마트 오버레이 (`PetOverlayService.kt`, `SmartOverlayLabScreen.kt`)**
   - **온디맨드 실행 (`Screen Play ON / 화면에 꺼내기`)**: 원할 때만 안드로이드 화면 위로 앱 아이콘 1개 크기(`58dp`)로 꺼내고 미니 룸으로 복귀.
   - **키보드 자동 회피 & 더블 탭 고스트 모드 (`FLAG_NOT_TOUCHABLE`)**: 키보드 상단 툴바 테두리로 회피하며, 더블 탭 시 30초간 반투명해지면서 터치가 뒤쪽 앱으로 그대로 통과.
   - **스마트폰 상태 연동 (충전·음악·배터리·자이로 센서)**: USB-C 충전 연결 시 도마뱀이 하단 충전 단자 위를 '따뜻한 온열 바위'로 인식해 납작 엎드려 몸을 지지고, 음악 재생 시 음표와 함께 리듬을 탑니다.
   - **미니 룸 장난감 깜짝 휴대 (10~15% 확률 이스터에그)**: 매번 들고 나오는 것이 아니라 화면에 꺼낼 때 낮은 확률로 가끔씩만 자신의 방 장난감(개껌, 털실 뭉치, 다육 잎)을 물고 나옵니다.
