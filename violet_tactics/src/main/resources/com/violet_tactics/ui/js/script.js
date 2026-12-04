const CSSGlobals = document.querySelector(":root");
const settingsButton = document.getElementById("settingsBtn");
const forfeitButton = document.getElementById("forfeitBtn");
const musicPlayer = document.getElementById("musicPlayer");

const battleGridFore = document.getElementById("battleGridFore");
const battleGridBack = document.getElementById("battleGridBack");
const tpBarLeft = document.getElementById("tpBarLeft");
const tpBarRight = document.getElementById("tpBarRight");
const leftTeam = document.getElementById("leftTeam");
const rightTeam = document.getElementById("rightTeam");
const initiative = document.getElementById("initiativeDisplay");
const characterMenu = document.getElementById("characterButtons");
const currAttackCard = document.getElementById("currAttack");
const nextAttackCard = document.getElementById("nextAttack");
const cardDiv = document.getElementById("cardDiv");
const crosshair = document.getElementById("crosshair");

let isCharacterMenuActive = false;
let currentCharacterButtonIndex = 0;
let currentCharacterAttackIndex = 0;
let characterMenuButtons = characterMenu.children;
let leftTeamChars = [];
let rightTeamChars = [];
let prevTime;
let isTargeting = false;

let currentTargetList = [];
let currentCasterID;
let targetIndex = 0;

class AnimationClass {
    constructor(name, image, frameWidth, frameHeight, frameCount, fps = 10) {
        this.name = name;
        this.image = image;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        this.frameCount = frameCount;
        this.fps = fps;
        this.currentFrame = 0;
        this.elapsedTime = 0;
    }

    update(deltaTime) {
        this.elapsedTime += deltaTime;
        const frameDuration = 1000 / this.fps;

        while (this.elapsedTime >= frameDuration) {
            this.elapsedTime -= frameDuration;
            this.currentFrame++;
            if (this.currentFrame >= this.frameCount) {
                this.currentFrame = 0;
                return true
            }
        }
        return false;
    }

    draw(ctx, x, y, scale = 2, flip = false) {
        const width = this.frameWidth * scale;
        const height = this.frameHeight * scale;

        ctx.save();
        ctx.imageSmoothingEnabled = false;

        if (flip) {
            ctx.translate(x + width, y);
            ctx.scale(-1, 1);
        } else {
            ctx.translate(x, y);
        }

        ctx.drawImage(
            this.image,
            this.currentFrame * this.frameWidth, 0,
            this.frameWidth, this.frameHeight,
            0, 0, width, height
        );

        ctx.restore();
    }

}

document.addEventListener("click", (event) => {
    if (!(event.target instanceof Element)) {
        return;
    }

    const button = event.target.closest("button");
    if (!button) {
        return;
    }

    button.classList.remove("is-clicking");
    void button.offsetWidth;
    button.classList.add("is-clicking");
});

document.addEventListener("animationend", (event) => {
    if (
        event.target instanceof HTMLButtonElement && event.target.classList.contains("is-clicking")
    ) {
        event.target.classList.remove("is-clicking");
    }

    if (
        event.target.parentElement.classList.contains("attackSwapping")
    ) {
        event.target.parentElement.classList.remove("attackSwapping");
        swapID();
    }
});

/*

A testament to my shame:

const bgDiv = document.getElementById("backgroundElements");
const combatGridDensity = 10;
function createBattleGridLine(type, index, layer, zIndex) {
    let offset = (layer == "fore") ? 10 : 15;
    let gridLine = document.createElement("img");
    gridLine.style.zIndex = zIndex;
    gridLine.className = `battleGrid_${layer}`;
    if (type == "h") {
        gridLine.style.width = `100vw`;
        gridLine.style.animation = `battleGrid_${layer}HorizontalAnimation 5s linear 0s infinite`;
        gridLine.src = "assets/battleGrid/battleGridLineHorizontal.svg";
        gridLine.style.left = `0vw`;
        gridLine.style.top = `${index*(100/combatGridDensity)-offset}vw`;
    } else if (type == "v") {
        gridLine.style.height = `100vh`;
        gridLine.style.animation = `battleGrid_${layer}VerticalAnimation 5s linear 0s infinite`;
        gridLine.src = "assets/battleGrid/battleGridLineVertical.svg";
        gridLine.style.top = `0vw`;
        gridLine.style.left = `${index*(100/combatGridDensity)-offset}vw`;
    }
    bgDiv.appendChild(gridLine);
}
function createBattleGrid() {
    for (let i = 0; i < combatGridDensity+1; i++) {
        createBattleGridLine("h", i, "fore", -2)
        createBattleGridLine("v", i, "fore", -3)
        createBattleGridLine("h", i, "back", -4)
        createBattleGridLine("v", i, "back", -5)
    }
}
createBattleGrid()

*/

function loadImage(url) {
    return new Promise((resolve, reject) => {
        const image = new Image();
        image.onload = () => resolve(image);
        image.onerror = () => reject(new Error(`Could not load image: ${url}`));
        image.src = url;
    });
}

async function loadCharacterJSON(name) {
    const character = JSON.parse(window.gameBridge.getCharacterJson(name, true));

    for (const animation of Object.values(character.animations)) {
        animation.image = await loadImage(
            window.gameBridge.getResourceUrl(animation.path, "/com/violet_tactics/ui/assets/")
        );
        animation.frameWidth = animation.width;
        animation.frameHeight = animation.height;
        animation.frameCount = animation.frames;
    }

    return character;
}

function playAudio(src) {
    musicPlayer.src = src;
    musicPlayer.play();
}

function allChars() {
    return leftTeamChars.concat(rightTeamChars);
}

function checkAnimationOf(elem) {
    return elem.getAnimations().some(animation => animation.playState === "running");
}

function getCSSGlobal(name) {
    const styleMap = computedStyleMap(CSSGlobals);
    return styleMap.getPropertyValue(name);
}

function adjustTP(side, percentage, mode) {
    const TPBar = document.getElementById(`tpBar${(side == "l") ? "Left" : "Right"}`);
    const cHeight = Number.parseFloat(TPBar.style.height) || 0;
    switch (mode) {
        case "set": {
            TPBar.style.height = `${percentage}%`;
            break;
        }
        case "add": {
            TPBar.style.height = `${cHeight+percentage}%`;
            break;
        }
        case "multiply": {
            TPBar.style.height = `${cHeight*percentage}%`;
            break;
        }
        default: {
            console.error("Unknown TP adjustment mode.");
            break;
        }
    }
}

function setCharacterHP(id, max, curr) {
    const unit = allChars().find(({ id: unitID }) => String(unitID) === String(id));
    if (!unit) {
        console.error(`Could not update health: no character with ID ${id}.`);
        return;
    }

    const maxHP = Number(max);
    const currentHP = Number(curr);
    if (!Number.isFinite(maxHP) || maxHP <= 0 || !Number.isFinite(currentHP)) {
        console.error(`Could not update health for character ${id}: invalid HP values.`);
        return;
    }

    const healthPercent = Math.max(0, Math.min(currentHP / maxHP, 1)) * 100;
    unit.hpBar.style.width = `${healthPercent}%`;
    unit.hpText.textContent = `${currentHP}/${maxHP}`;
}

// function setAttackCard(card, name, dmg, times, cost, energies, description) {
function setAttackCard(IDRoot, name, dmg, times, cost, energies, description) {
    const card = document.getElementById(IDRoot);
    if (!card) {
        console.error(`Could not update attack card: no card with ID ${IDRoot}.`);
        return;
    }
    card.querySelector(".attackName").textContent = name;
    card.querySelector(".energySpan").textContent = energies;
    card.querySelector("span").textContent = description;
}

function target(targetType, casterID) {
    isTargeting = true;
    crosshair.classList.remove("hidden");
    currentCasterID = casterID;
    currentTargetList = getCharacterTeam(casterID, (targetType === "enemy"));

    targetIndex = 0;
    const unit = currentTargetList[targetIndex];
    const rect = unit.canvas.getBoundingClientRect();
    setUnitFocus(unit.id, true);
    alignCrosshair(rect, unit);
}

// TODO: 
// Finihs targettingMode()

function swapID() {
    const currentID = currAttackCard.id;
    currAttackCard.id = nextAttackCard.id;
    nextAttackCard.id = currentID;
}

const gridAnimations = new WeakMap();

function interpolateColour(start, end, progress) {
    return `rgb(${Math.round(start.r + (end.r - start.r) * progress)}, 
    ${Math.round(start.g + (end.g - start.g) * progress)},
    ${Math.round(start.b + (end.b - start.b) * progress)})`;
}

function parseRGB(colour) {
    const match = colour.match(/rgba?\(\s*(\d+)[,\s]+(\d+)[,\s]+(\d+)/);
    if (!match) {throw new Error(`Invalid RGB colour: ${colour}`);}
    return {r: Number(match[1]), g: Number(match[2]), b: Number(match[3])};
}

function setGridColour(element, colour, duration) {
    const previousAnimation = gridAnimations.get(element);
    if (previousAnimation) {
        cancelAnimationFrame(previousAnimation);
    }
    const startColour = parseRGB(getComputedStyle(element).color);
    const endColour = parseRGB(colour);
    const startTime = performance.now();

    function animate(currentTime) {
        const progress = Math.min((currentTime - startTime)/duration, 1);
        element.style.color = interpolateColour(startColour, endColour, progress);
        if (progress < 1) {
            gridAnimations.set(element, requestAnimationFrame(animate));
        } else {
            element.style.color = colour;
            gridAnimations.delete(element);
        }
    }

    gridAnimations.set(element, requestAnimationFrame(animate));
}

function setForeGridColour(colour) {
    setGridColour(battleGridFore, colour, 500);
}

function setBackGridColour(colour) {
    setGridColour(battleGridBack, colour, 500);
}

function setWinningGridStyle(isSethWinning) {
    if (isSethWinning) {
        setBackGridColour("rgb(68, 0, 68)");
        setForeGridColour("rgb(145, 0, 145)");
    } else {
        setBackGridColour("rgb(0, 44, 66)");
        setForeGridColour("rgb(0, 88, 143)");
    }
}

function setAnimation(character, name, canvas) {
    if (character.currentAnimationName === name) return;

    const data = character.animations[name];
    const scale = 2;

    canvas.width = data.frameWidth * scale;
    canvas.height = data.frameHeight * scale;

    const animation = new AnimationClass(
        name,
        data.image,
        data.frameWidth,
        data.frameHeight,
        data.frameCount,
        data.fps
    );

    character.AnimationClass = animation;
    character.currentAnimationName = name;
    animation.draw(canvas.getContext("2d"), 0, 0, scale, character.flip);
}

function addCharacter(character, team='l', ID) {
    const charTeamList = (team == 'l' ? leftTeamChars : rightTeamChars);
    if (charTeamList.length >= 7) return;

    let charContainer = document.createElement("div");
    let spriteCanvas = document.createElement("canvas");
    let hpBarCase = document.createElement("div");
    let hpBar = document.createElement("div");
    let hpText = document.createElement("span");

    character.flip = (team == 'r');
    charContainer.classList.add("charContainer");
    charContainer.id = character.name.toLowerCase() + "Div";
    charContainer.classList.add("defocusedCharacter");
    spriteCanvas.classList.add("spriteCanvas");
    spriteCanvas.id = character.canvasID;
    hpBarCase.classList.add("hpBarCase");
    hpBarCase.classList.add((team == 'r') ? "right" : "left");
    hpBar.classList.add("hpBar");
    hpText.classList.add("hpText");

    hpBarCase.appendChild(hpBar);
    hpBarCase.appendChild(hpText);
    charContainer.appendChild(spriteCanvas);
    charContainer.appendChild(hpBarCase);
    (team == 'l' ? leftTeam : rightTeam).appendChild(charContainer);

    setAnimation(character, "battleStart", spriteCanvas);
    charTeamList.push({character: character, canvas: spriteCanvas, container: charContainer, hpBar: hpBar, hpText: hpText, id: ID});
    window.gameBridge.setCharacterHealth(ID);
}

function getCharacterByName(characterName) {
    return allChars().find(({ character }) =>
        character.name.toLowerCase() === characterName.toLowerCase()
    );
}

function getCharacterTeam(characterID, reverse) {
    const id = String(characterID);
    if (reverse && leftTeamChars.some(({ id: unitID }) => String(unitID) === id)) return rightTeamChars;
    if (leftTeamChars.some(({ id: unitID }) => String(unitID) === id)) return leftTeamChars;
    if (reverse && rightTeamChars.some(({ id: unitID }) => String(unitID) === id)) return leftTeamChars;
    if (rightTeamChars.some(({ id: unitID }) => String(unitID) === id)) return rightTeamChars;
    return null;
}

// window.addEventListener("load", (e) => {
//     playAudio("../assets/audio/petal_dance.mp3");
// })

document.getElementById("phone").addEventListener("click", async () => {
    try {
        window.turnHandler.phoneSignal();
        // let teamVar = turnCounter%2 ? 'l' : 'r';
        // arrangeUnits();
        // adjustTP(teamVar, 10, "add")
    } catch (error) {
        console.error("Could not load character:", error);
    }
});

function setInitiativeDisplay(name) {
    initiative.textContent = name;
}

function setUnitFocus(characterID, focus) {
    const unit = allChars().find(({ id }) => String(id) === String(characterID));
    if (!unit) {
        console.error(`Could not set focus: no character with ID ${characterID}.`);
        return;
    }
    const characterParentDiv = unit.container;
    if (focus) {
        for (const { container } of allChars()) {
            container.classList.add("defocusedCharacter");
        }
        characterParentDiv.classList.remove("defocusedCharacter");
    } else {
        characterParentDiv.classList.add("defocusedCharacter");
    }
}

function setSingleUnitFocus(characterID, focus) {
    const unit = allChars().find(({ id }) => String(id) === String(characterID));
    if (!unit) {
        console.error(`Could not set focus: no character with ID ${characterID}.`);
        return;
    }
    const characterParentDiv = unit.container;
    if (focus) {
        characterParentDiv.classList.remove("defocusedCharacter");
    } else {
        characterParentDiv.classList.add("defocusedCharacter");
    }
}

function arrangeUnits() {
    let index = leftTeamChars.length-1;
    for (const { container } of leftTeamChars) {
        container.style.bottom = `${(index*2)}vw`;
        container.style.left   = `${(index*3)}vw`;
        index--;
    }

    index = rightTeamChars.length-1;
    for (const { container } of rightTeamChars) {
        container.style.bottom = `${(index*2)}vw`;
        container.style.right  = `${(index*3)}vw`;
        index--;
    }
}

window.spawnCharacterFromJava = async function (name, team, id) {
    try {
        const character = await loadCharacterJSON(name);
        addCharacter(character, team, id);
        arrangeUnits();
    } catch (error) {
        console.error(`Could not spawn ${name}:`, error);
    }
};

function alignCrosshair(rect, unit) {
    const rectX = (getCharacterTeam(unit.id, false) === leftTeamChars) ? rect.left : rect.right;
    crosshair.style.left = `${rectX}px`;
    crosshair.style.top = `${rect.top}px`;
}

function resetMenuButtons() {
    isCharacterMenuActive = false;
    currentCharacterButtonIndex = 0;
    for (const btn of characterMenuButtons) {
        btn.classList.remove("selectedCharacterMenuButton");
    }
    cardDiv.classList.remove("attackSelected");
}

document.addEventListener("keydown", (event) => {
    // window.gameBridge.log(
    //     window.gameBridge.log(JSON.stringify({
    //         key: event.key,
    //         code: event.code,
    //         keyCode: event.keyCode,
    //         which: event.which
    //     }))
    // );
    if (!isTargeting) {

        const currentButton = characterMenuButtons[currentCharacterButtonIndex];

        switch (event.which) {
            case 39: { //RIGHT ARROW
                cardDiv.classList.remove("attackSwapping");
                currentButton.classList.remove("selectedCharacterMenuButton");
                if (++currentCharacterButtonIndex >= characterMenuButtons.length) {
                    currentCharacterButtonIndex--;
                }
                break;
            }
            case 37: { //LEFT ARROW
                cardDiv.classList.remove("attackSwapping");
                currentButton.classList.remove("selectedCharacterMenuButton");
                if (--currentCharacterButtonIndex < 0) {
                    currentCharacterButtonIndex++;
                }
                break;
            }
            // case 38: { //UP ARROW
            //     if (--currentCharacterAttackIndex < 0 && cardDiv.classList.contains("attackSelected")) {
            //         currentCharacterAttackIndex++;
            //         cardDiv.classList.add("attackSwapping");
            //         currAttackCard.classList.replace("currAttackCard", "nextAttackCard");
            //         nextAttackCard.classList.replace("nextAttackCard", "currAttackCard");
            //     }
            //     break;
            // }
            case 40: { //DOWN ARROW
                if (cardDiv.classList.contains("attackSelected") && !checkAnimationOf(currAttackCard)) {
                    cardDiv.classList.add("attackSwapping");
                    window.turnHandler.cardIteration();
                }
                break;
            }
            case 32: { //SPACE
                if (isCharacterMenuActive) {
                    currentButton.click();
                    window.turnHandler.actionSelected(characterMenuButtons[currentCharacterButtonIndex].id);
                }
                break;
            }
        }
        currentCharacterButtonIndex = isCharacterMenuActive ? currentCharacterButtonIndex : 0;
        characterMenuButtons[currentCharacterButtonIndex].classList.add("selectedCharacterMenuButton");
        
        isCharacterMenuActive = true;
        
        if (characterMenuButtons[currentCharacterButtonIndex].id === "attackBtn") {
            cardDiv.classList.add("attackSelected");
        } else {
            cardDiv.classList.remove("attackSelected");
        }

    } 
    else 
    {
        if ([16, 32, 38, 40].includes(event.which)) {            
            switch (event.which) {
                case 38: { //UP ARROW
                    if (--targetIndex < 0) {targetIndex++;}
                    break;
                }
                case 40: { //DOWN ARROW
                    if (++targetIndex >= currentTargetList.length) {targetIndex--;}
                    break;
                }
                case 16: { //RSHIFT
                    isTargeting = false;
                    crosshair.classList.add("hidden");
                    window.turnHandler.cancelTargetting();
                    return;
                }
                case 32: { //SPACE
                    isTargeting = false;
                    crosshair.classList.add("hidden");
                    window.turnHandler.passAttackRequest(currentTargetList[targetIndex].id);
                    return;
                }
            }
            
            const unit = currentTargetList[targetIndex];
            const rect = unit.canvas.getBoundingClientRect();
            setUnitFocus(unit.id, true);
            alignCrosshair(rect, unit);
        }
    }
})

// region EXECUTION

function mainLoop(stamp) {
    const deltaTime = (prevTime === undefined) ? 0 : Math.min(stamp - prevTime, 100)

    prevTime = stamp;

    for (const { character, canvas } of allChars()) {
        const animation = character.AnimationClass;
        if (!animation) continue;

        const ctx = canvas.getContext("2d");
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        ctx.imageSmoothingEnabled = false;
        animation.draw(ctx, 0, 0, 2, character.flip);

        if (animation.update(deltaTime)) {
            if (character.AnimationClass.name == "battleStart") {setAnimation(character, "idle", canvas)}
        }
    }

    requestAnimationFrame(mainLoop);
}
requestAnimationFrame(mainLoop);