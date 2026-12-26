> This is an unofficial project. Please do not report any issues to the original author.  
> 這是一個非官方項目。請不要向原作者報告任何問題。

# More Backpack Upgrades (更多背包升級)

More Backpack Upgrades is an addon for **Sophisticated Backpacks** that seamlessly bridges the gap between your portable storage and your **Refined Storage** network.  
*(更多背包升級是 Sophisticated Backpacks（精妙背包）的擴展模組，為你的隨身背包與 Refined Storage（精緻存儲）數位網路之間架起無縫連結的橋樑。)*

Forget about manually emptying your backpack after a mining trip or running out of materials while building. With these upgrades, items, fluids, XP, energy, and even ammunition can be directly routed between your backpack and your digital storage system!  
*(告別每次挖礦歸來手動倒背包、或是建築與戰鬥時物資不足的煩惱。裝備專屬升級卡後，物品、流體、經驗、電力甚至彈藥皆可直接與背包及基地 RS 數位儲存系統即時雙向交互！)*

---

## ⚡ Wireless & Dimensional Architecture (無線連線與次元網路體系)

Instead of crafting separate dimensional tiers for every single upgrade, connectivity is unified and modular:  
*(所有功能型無線升級皆採統一的無線架構，無須為每個功能重複製作次元版本：)*

- **📶 Wireless Upgrades (無線升級)**
  - **Range (範圍)**: Requires coverage from a Refined Storage Wireless Transmitter in the same dimension. *(預設必須身處同維度，且在基地的 Refined Storage 無線發射器訊號覆蓋範圍之內。)*
  - **Role (定位)**: Mid-game wireless connectivity for base vicinity and resource management. *(中前期的基地周邊無線擴充方案。)*
- **🌌 Dimensional Network Upgrade (次元網路升級)**
  - **Range (範圍)**: Unlimited range & cross-dimensional — no linking required! *(無限距離且支援跨維度，無須綁定控制器！)*
  - **Player-Wide & Placed Backpack Boost (隨身與放置雙效增幅)**: Installing and enabling one Dimensional Network Upgrade in any backpack you carry removes range and dimension limits for all Wireless Upgrades and Refined Storage portable terminals (Wireless Grid, Wireless Crafting Grid, etc.) you carry. When placed down as a block, it also grants unlimited range and cross-dimensional access to all upgrades inside **that placed backpack** (without affecting nearby players). *(在身上任一背包內安裝並啟用一個次元網路升級，即可讓玩家身上所有無線升級與隨身攜帶的 RS 便攜式終端突破距離與維度限制；將裝有此升級的背包放置在地時，該背包內的升級同樣享有跨維度無線連線效果，且不會影響附近其他玩家。)*

---

## ⚠️ General Upgrade Rules (通用升級規則)

- **Strictly One per Type (同類型唯一)**: Only one upgrade of each function can be installed in a single backpack. *(同功能升級在單一背包內僅限安裝一個。)*
- **Smart Priority Routing (智慧優先級路由)**: Features an interactive GUI toggle (**Network First ⇄ Backpack First**; ammo upgrades also support **Inventory** priority). If the prioritized storage is full or unavailable, items safely fall back to secondary storage without loss. *(升級介面支援【網路優先 ⇄ 背包優先】一鍵切換，彈藥升級另支援【物品欄】優先級；當優先目標已滿或離線時自動回退防掉落，保證物資安全。)*
- **In-World & Wearable Support (穿戴與放置方塊雙支援)**: Upgrades function seamlessly whether the backpack is worn by a player or placed down as a block in the world. *(同時支援玩家隨身穿戴與放置在地上的背包方塊。)*
- **Visual State Feedback (綁定狀態動態外觀)**: Bound wireless upgrades dynamically switch to their active glowing texture in your hand, inventory, and GUI tabs. *(需綁定的升級卡在綁定至 RS 網路後，物品外觀貼圖會動態切換為已連線發光狀態。)*

---

## 🔗 How to Link (如何綁定)

*(Not required for the Dimensional Network Upgrade or Ammo Upgrade. / 次元網路升級與彈藥升級無須綁定。)*

1. Hold the wireless upgrade in your main hand. *(將無線升級卡拿在主手。)*
2. **Shift + Right-Click** on a Refined Storage Controller (or connected network node). *(按住 **Shift + 右鍵** 點擊 Refined Storage 的控制器或網路節點。)*
3. The tooltip will display the bound coordinates, and the item texture will switch to its active linked state. *(升級卡 Tooltip 將顯示綁定座標，且外觀貼圖會切換為已連線狀態。)*

---

## 🛠️ Upgrades (專屬升級列表)

### 🌌 Dimensional Network Upgrade (次元網路升級)
- **Wireless Base Station (無線基站)**: Unlocks unlimited range and cross-dimensional access for all wireless upgrades and RS portable terminals carried by the player, as well as upgrades inside a placed backpack containing it (still respects network power, chunk loading, and security permissions). *(啟用後即成為無線基站，讓玩家身上所有無線升級與 RS 便攜終端—以及放置狀態下該背包內的升級—皆可無視距離與維度連線，同時仍遵循網路電力、區塊載入與安全權限設定。)*

### 🧲 Wireless Magnet Upgrade (無線磁鐵升級)
- **Item & XP Vacuum (物品與經驗球吸取)**: Automatically vacuums ground item drops and XP orbs directly into your RS network or backpack. *(自動將周圍地面上的掉落物與經驗球吸入網路或背包儲罐中。)*
- **Configurable (可配置)**: Advanced filter controls (whitelist/blacklist/backpack contents match). *(支援進階過濾面板：白名單、黑名單與背包現有內容比對。)*

### 📥 Wireless Pickup Upgrade (無線拾取升級)
- **Direct Routing (拾取直入網路)**: Items collected by walking over them are routed straight into your digital storage instead of clogging backpack slots. *(玩家走過拾取的物品直接存入網路，不佔用隨身背包空間。)*

### 🍖 Wireless Feeding Upgrade (無線餵食升級)
- **Auto-Feeding (自動餵食)**: Automatically feeds the player by pulling food directly from the network or backpack. *(飢餓度下降時，自動從網路或背包調取合適的食物餵食玩家。)*
- **Configurable (可配置)**: Customizable hunger thresholds and immediate feeding when hurt. *(支援設定進食飢餓度閾值，以及受傷時立即進食選項。)*

### 🔄 Wireless Refill Upgrade (無線補貨升級)
- **Auto-Replenish & Pick Block (自動補貨與中鍵選取)**: Automatically replenishes designated hotbar or inventory items (building blocks, torches, rockets, etc.) and supports block-picking directly from the network. *(快捷欄或目標欄物資消耗時自動從網路補齊，並支援直接從網路中鍵挑選方塊。)*

### 📦 Wireless Restock Upgrade (無線取貨升級)
- **GUI Quick Restock (介面一鍵取貨)**: Press the Quick Restock button in the GUI to pull filtered materials from your linked network into the backpack. *(背包介面內嵌【一鍵取貨】按鈕，點擊即可從網路快速補齊過濾清單中的物料。)*
- **Container & Cross-RS Interact (容器／跨網路提取)**: Shift + Right-Click external chests, machines, or RS nodes to restock items according to your filter rules and priority. *(Shift + 右鍵點擊外部容器、機器或 RS 節點，依過濾器與優先級快速提取目標物品，並支援跨 RS 網路交換。)*

### 🗳️ Wireless Deposit Upgrade (無線卸貨升級)
- **GUI Quick Deposit (介面一鍵卸貨)**: Press the Quick Deposit button in the GUI to dump matching backpack items straight into your linked network. *(背包介面內嵌【一鍵卸貨】按鈕，點擊即可將背包中的物資存入網路。)*
- **External & Cross-RS Dumper (外部／跨網路卸貨)**: Shift + Right-Click external containers or RS nodes to rapidly offload matching materials. *(Shift + 右鍵點擊外部容器或 RS 節點快速卸下物料；同時安裝卸貨與取貨升級時，會依序先卸貨再取貨。)*

### 🌊 Wireless Pump Upgrade (無線液泵升級)
- **Virtual Fluid Network (虛擬無線流體庫)**: Works even without a backpack tank installed by interacting directly with your RS network's fluid storage. *(即使背包未安裝儲罐升級，也能直接以網路作為虛擬流體庫進行抽吸與排放。)*
- **Multi-Target & Quick Transfer (多目標交互與一鍵存取)**: Supports in-world fluids, adjacent pipes/tanks, handheld containers, plus GUI Quick Deposit / Quick Extract buttons for backpack tanks. *(支援世界流體、相鄰管道儲罐與手持容器互動，並內建儲罐 ⇄ 網路一鍵存入／提取按鈕。)*

### ✨ Wireless XP Pump Upgrade (無線經驗泵升級)
- **3-Way XP Management (三端經驗存取)**: Seamlessly transfers XP between the player, backpack tank, and bound RS network with automatic input/output/keep-level modes and manual level buttons. *(在玩家、背包儲罐與網路之間自由存取經驗，支援自動存入／輸出／維持目標等級與手動存取按鈕。)*
- **Mending & Quick Transfer (經驗修補與一鍵存取)**: Automatically repairs damaged Mending gear using XP from your network/tank, plus GUI Quick Deposit / Quick Extract buttons. *(支援使用網路或儲罐中的經驗自動修補帶修補附魔的裝備，並附帶一鍵存入／提取按鈕。)*

### 🧪 Wireless Alchemy Upgrade (無線鍊金升級)
- **Smart Bio-Monitor (智慧狀態施藥)**: Continuously monitors player or nearby entity conditions (low health, burning, drowning, debuffs, etc.) and automatically applies potions, golden apples, or milk from the network. *(即時監測玩家與周圍實體狀態，自動從網路調取藥水、金蘋果或牛奶施用。)*
- **Container Recycling (空瓶／鐵桶自動回收)**: Empty glass bottles and buckets are automatically routed back into the network or backpack. *(飲用後產生的空玻璃瓶與鐵桶會自動回收至網路或背包，零雜物殘留。)*

### 🔋 Wireless Battery Upgrade (無線電力升級)
- **Safe RS Energy Draw (安全網路供電)**: Draws FE from the bound RS network to keep the backpack battery charged while automatically reserving at least 10% (min 1,000 FE) so your RS network never powers down. *(從綁定網路抽取電力為背包電池充電，並自動保留至少 10%（最低 1,000 FE）緩衝電量，絕不抽乾網路。)*
- **Auto-Charge Toggle (自動充電開關)**: Toggleable auto-charging for powered items inside your backpack, player inventory, armor, and Curios slots. *(內建自動充電開關，開啟後會自動為背包內、物品欄、裝備欄與飾品欄中的耗電裝備充電。)*

---

## 🔫 Optional TaCZ Integration (選配 TaCZ 聯動升級)

*(Soft dependency: Only craftable and visible in the creative tab when Timeless and Classics Zero (TaCZ) is installed. Removing TaCZ will not delete existing items from your world. / 軟依賴設計：僅在安裝 TaCZ 時可合成並顯示於創造欄；移除 TaCZ 不會導致舊存檔物品消失。)*

### 🔫 Ammo Upgrade (彈藥升級)
- **Direct Backpack Supply (背包直接供彈)**: Allows TaCZ firearms to reload and fire directly using loose ammo, ammo boxes, and creative ammo boxes stored inside your backpack, with real-time HUD ammo synchronization. *(讓 TaCZ 槍械直接取用背包內的散裝子彈、彈藥箱與創造彈藥箱進行換彈與射擊，並即時同步右下角 HUD 備彈數。)*
- **Priority Toggle (優先級切換)**: Switch between **Backpack First** and **Inventory First**. *(支援【背包優先 ⇄ 物品欄優先】一鍵切換。)*

### 📡 Wireless Ammo Upgrade (無線彈藥升級)
- **Network + Backpack Supply (網路與背包雙重供彈)**: Extends ammo supply to your bound RS network (compatible with the Dimensional Network Upgrade for cross-dimensional resupply). *(進一步整合綁定的網路彈藥庫存，搭配次元網路升級即可實現跨維度火力支援。)*
- **3-Way Priority Routing (三段優先級切換)**: Cycle between **Network**, **Backpack**, and **Inventory** priority (`Network → Inventory → Backpack` / `Backpack → Inventory → Network` / `Inventory → Backpack → Network`). *(支援【網路 / 背包 / 物品欄】三段優先級切換。)*

---

## 🛠️ Requirements (前置需求)

- **Minecraft**: `1.21.1`
- **Mod Loader**: `NeoForge`
- **Required Mods (必裝前置)**:
  - [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks)
  - [Sophisticated Core](https://www.curseforge.com/minecraft/mc-mods/sophisticated-core)
  - [Refined Storage 2](https://www.curseforge.com/minecraft/mc-mods/refined-storage)
- **Optional Mods (選配聯動)**:
  - [Timeless and Classics Zero (TaCZ)](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero)

---

## 📝 Credits & License (鳴謝與授權)

- **Original Author (原作者)**: 空枝霁雨 (KongZhiJiYu) — More Backpack Upgrades ([Modrinth](https://modrinth.com/mod/more-backpack-upgrades))
- **Modifications & Updates (重構與功能擴展)**: TerrySet
- **License (開源授權)**: LGPL-2.1
