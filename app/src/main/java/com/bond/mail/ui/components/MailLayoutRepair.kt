package com.bond.mail.ui.components

/** Repair collapsed text flows after Chromium resolves stylesheet widths and floats. */
internal val MAIL_LAYOUT_REPAIR_SCRIPT = """
    (function() {
      const root=document.getElementById('bondmail-message-body');
      if(!root) return false;
      const set=(el,key,value)=>el.style.setProperty(key,value,'important');
      const repair=()=>{
        const candidates=[...root.querySelectorAll('div,section,article,main')];
        for(const el of candidates) {
          const s=getComputedStyle(el);
          if(s.display!=='block' || s.visibility!=='visible' || Number(s.opacity)===0 ||
             !['hidden','auto','scroll'].includes(s.overflowX) ||
             el.textContent.trim().length<80 || el.closest('[hidden],[aria-hidden="true"]')) continue;
          const rect=el.getBoundingClientRect(), parent=el.parentElement.getBoundingClientRect();
          if(rect.width>=32 || rect.height<80 || parent.width<160) continue;
          // Only intervene when clearing a preceding float actually restores the text column.
          // Narrow intentional columns, hidden preheaders and fixed canvases are left alone.
          const old=el.style.getPropertyValue('clear'), priority=el.style.getPropertyPriority('clear');
          set(el,'clear','both');
          if(el.getBoundingClientRect().width<parent.width/2) {
            if(old) el.style.setProperty('clear',old,priority); else el.style.removeProperty('clear');
            continue;
          }
          const previous=el.previousElementSibling;
          if(previous && getComputedStyle(previous).display==='block' &&
             [...previous.querySelectorAll('*')].some(child=>getComputedStyle(child).cssFloat!=='none')) {
            // Fixed-height headers can let their floating logo escape into the next paragraph.
            set(previous,'height','auto');
            set(previous,'display','flow-root');
          }
          el.dataset.bondmailRepairedFlow='true';
          if(root.dataset.bondmailDisplayMode!=='ORIGINAL') {
            if(parseFloat(s.marginTop)<12) set(el,'margin-top','12px');
            for(const text of [el,...el.querySelectorAll('p,span,a,li,td,th,strong,b,em,u')]) {
              const style=getComputedStyle(text);
              if(text.textContent.trim() && parseFloat(style.fontSize)>0 && parseFloat(style.fontSize)<14) {
                set(text,'font-size','14px');
                set(text,'line-height','1.6');
              }
            }
          }
        }
        // Some statement templates use print-sized 8px prose even when no float has collapsed
        // yet (for example before the logo loads). Give substantial paragraph groups a readable
        // floor without inflating short preheaders, spacers, image labels or the original mode.
        if(root.dataset.bondmailDisplayMode!=='ORIGINAL') {
          for(const el of candidates) {
            const s=getComputedStyle(el);
            if(s.display==='none' || s.visibility!=='visible' || Number(s.opacity)===0 ||
               parseFloat(s.fontSize)<=0 || parseFloat(s.fontSize)>=12 ||
               el.closest('[hidden],[aria-hidden="true"],footer') ||
               [...el.children].filter(child=>child.tagName==='P' && child.textContent.trim()).length<3 ||
               el.textContent.trim().length<200) continue;
            set(el,'font-size','14px');set(el,'line-height','1.6');
          }
        }
        // Data tables need one shared column grid. Sender CSS occasionally turns THEAD into
        // an inline table, making its columns only a fraction of the body columns' width.
        for(const table of root.querySelectorAll('table')) {
          if(table.dataset.bondmailReadableTable || table.querySelector('table') ||
             !table.querySelector('thead,th') || table.rows.length<2) continue;
          const rows=[...table.rows];
          const columns=Math.max(...rows.map(row=>[...row.cells].reduce((n,c)=>n+c.colSpan,0)));
          if(columns<2 || table.textContent.trim().length<80) continue;
          table.dataset.bondmailReadableTable='true';
          set(table,'display','table');
          for(const section of table.children) {
            const display={THEAD:'table-header-group',TBODY:'table-row-group',TFOOT:'table-footer-group'}[section.tagName];
            if(display) set(section,'display',display);
          }
          rows.forEach(row=>{set(row,'display','table-row');[...row.cells].forEach(cell=>set(cell,'display','table-cell'))});
          if(root.dataset.bondmailDisplayMode==='ORIGINAL') continue;
          const wrap=document.createElement('bondmail-table-scroll');
          set(wrap,'display','block');set(wrap,'width','100%');set(wrap,'max-width','100%');
          // A percentage scroll wrapper inside a table cell otherwise contributes its child's
          // full min-content width to every ancestor table, widening the entire message.
          set(wrap,'contain','inline-size');set(wrap,'min-width','0');
          set(wrap,'overflow-x','auto');set(wrap,'margin','8px 0 16px');
          wrap.tabIndex=0;
          wrap.setAttribute('role','region');
          const hint=root.dataset.bondmailTableHint || '';
          if(hint) wrap.setAttribute('aria-label',hint);
          table.before(wrap);wrap.appendChild(table);
          const width=Math.max(columns*144,wrap.clientWidth);
          set(table,'width',width+'px');set(table,'min-width',width+'px');set(table,'max-width','none');
          set(table,'table-layout','fixed');set(table,'border-collapse','collapse');
          for(const cell of rows.flatMap(row=>[...row.cells])) {
            set(cell,'width','auto');set(cell,'min-width','0');set(cell,'padding','10px 12px');
            set(cell,'vertical-align','top');
            for(const text of [cell,...cell.querySelectorAll('p,span,a,strong,b,em,u')]) {
              set(text,'font-size','14px');set(text,'line-height','1.5');
              set(text,'white-space','normal');set(text,'word-break','normal');set(text,'overflow-wrap','break-word');
            }
          }
          if(width>wrap.clientWidth+1 && hint) {
            const label=document.createElement('bondmail-table-hint');
            label.textContent='↔ '+hint;
            set(label,'display','block');set(label,'font-size','12px');set(label,'line-height','1.5');
            set(label,'margin-top','12px');
            wrap.before(label);
          }
        }
        // Percentage-sized newsletter images can contribute their original 480/600px
        // min-content width to an auto-layout table, even with max-width:100%. Only
        // repair tables that actually overflow the phone; fixed canvases and scrollable
        // data tables retain their intentional geometry.
        if(root.dataset.bondmailDisplayMode!=='ORIGINAL' && !document.getElementById('bondmail-desktop-canvas')) {
          const rootStyle=getComputedStyle(root);
          const available=root.getBoundingClientRect().width*(1-
            (parseFloat(rootStyle.paddingLeft)+parseFloat(rootStyle.paddingRight))/root.clientWidth);
          for(const table of root.querySelectorAll('table')) {
            const parent=table.parentElement;
            const parentStyle=getComputedStyle(parent);
            const parentWidth=parent.getBoundingClientRect().width*(1-
              (parseFloat(parentStyle.paddingLeft)+parseFloat(parentStyle.paddingRight))/Math.max(1,parent.clientWidth));
            const limit=Math.min(available,parentWidth);
            if(table.closest('bondmail-table-scroll') ||
               table.getBoundingClientRect().width<=limit+1) continue;
            set(table,'width','100%');set(table,'max-width','100%');set(table,'min-width','0');
            set(table,'table-layout','fixed');
            for(const row of table.rows) {
              const cells=[...row.cells];
              const fixed=cells.map(cell=>Number(cell.getAttribute('width'))||0);
              const total=fixed.reduce((sum,width)=>sum+width,0);
              if(cells.length===1 && cells[0].getBoundingClientRect().width>limit+1) {
                set(cells[0],'width','100%');set(cells[0],'min-width','0');
              } else if(cells.length>1 && fixed.every(width=>width>0) && total>limit) {
                cells.forEach((cell,index)=>{set(cell,'width',(fixed[index]/total*100)+'%');set(cell,'min-width','0')});
              }
            }
          }
        }
      };
      repair();
      if(!root.dataset.bondmailFlowWatcher) {
        root.dataset.bondmailFlowWatcher='true';
        let frame=0;
        const schedule=()=>{cancelAnimationFrame(frame);frame=requestAnimationFrame(repair)};
        root.addEventListener('load',schedule,true);
        window.addEventListener('resize',schedule);
      }
      return true;
    })();
""".trimIndent()
