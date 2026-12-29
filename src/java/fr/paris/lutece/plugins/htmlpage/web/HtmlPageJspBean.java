/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.htmlpage.web;

import fr.paris.lutece.portal.service.security.SecurityRefusalLog;
import fr.paris.lutece.plugins.htmlpage.business.HtmlPage;
import fr.paris.lutece.plugins.htmlpage.business.HtmlPageHome;
import fr.paris.lutece.plugins.htmlpage.service.EnumStatus;
import fr.paris.lutece.plugins.htmlpage.service.IHtmlPageService;
import fr.paris.lutece.plugins.htmlpage.utils.HtmlPageUtil;
import fr.paris.lutece.portal.business.role.RoleHome;
import fr.paris.lutece.api.user.User;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.portal.service.util.AppPathService;
import fr.paris.lutece.portal.service.workgroup.AdminWorkgroupService;
import fr.paris.lutece.portal.web.constants.Messages;
import fr.paris.lutece.util.ReferenceItem;
import fr.paris.lutece.util.ReferenceList;
import fr.paris.lutece.util.html.AbstractPaginator;
import fr.paris.lutece.util.html.HtmlTemplate;
import fr.paris.lutece.util.url.UrlItem;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;

/**
 *
 * @author lenaini
 */
@SessionScoped
@Named
public class HtmlPageJspBean extends AbstractManageHtmlPageJspBean <Integer, HtmlPage>
{
    private static final Logger LOGGER = LogManager.getLogger( );
    // Right
    public static final String RIGHT_MANAGE_HTMLPAGE = "HTMLPAGE_MANAGEMENT";

    // properties for page titles
    private static final String PROPERTY_PAGE_TITLE_HTMLPAGE_LIST = "htmlpage.manage_htmlpage.pageTitle";
    private static final String PROPERTY_PAGE_TITLE_MODIFY = "htmlpage.modify_htmlpage.pageTitle";
    private static final String PROPERTY_PAGE_TITLE_CREATE = "htmlpage.create_htmlpage.pageTitle";

    // Messages
    private static final String MESSAGE_CONFIRM_REMOVE_HTMLPAGE = "htmlpage.message.confirmRemoveHtmlPage";
    private static final String MESSAGE_INVALID_DATE_START = "htmlpage.message.invalidDateStart";
    private static final String MESSAGE_INVALID_DATE_END = "htmlpage.message.invalidDateEnd";
    private static final String MESSAGE_INVALID_DATE_END_BEFORE_DATE_START = "htmlpage.message.dateEndBeforeDateStart";
    private static final String MESSAGE_HTMLPAGE_INVALID = "htmlpage.message.pageInvalid";
    
    // Markers
    private static final String MARK_LIST_HTMLPAGE_LIST = "htmlpage_list";
    private static final String MARK_WORKGROUPS_LIST = "workgroups_list";
    private static final String MARK_WORKGROUP_LABELS = "workgroup_labels";
    private static final String MARK_WEBAPP_URL = "webapp_url";
    private static final String MARK_PROD_URL = "prod_url";
    
    private static final String MARK_LOCALE = "locale";
    private static final String MARK_HTML_CONTENT = "html_content";
    private static final String MARK_HTMLPAGE = "htmlpage";
    private static final String MARK_ROLES_LIST = "roles_list";
    private static final String MARK_STATUS = "status_list";

    // parameters
    private static final String PARAMETER_HTMLPAGE_ID = "id_htmlpage";
    private static final String PARAMETER_HTMLPAGE_DESCRIPTION = "description";
    private static final String PARAMETER_HTMLPAGE_STATUS = "status";
    private static final String PARAMETER_HTMLPAGE_WORKGROUP = "workgroup";
    private static final String PARAMETER_HTMLPAGE_HTML_CONTENT = "html_content";
    private static final String PARAMETER_ID_HTMLPAGE_LIST = "htmlpage_list_id";
    private static final String PARAMETER_HTMLPAGE_ROLE = "role";
    private static final String PARAMETER_HTMLPAGE_DATE_START = "date_start";
    private static final String PARAMETER_HTMLPAGE_DATE_END = "date_end";
    
    // templates
    private static final String TEMPLATE_MANAGE_HTMLPAGE = "/admin/plugins/htmlpage/manage_htmlpage.html";
    private static final String TEMPLATE_CREATE_HTMLPAGE = "/admin/plugins/htmlpage/create_htmlpage.html";
    private static final String TEMPLATE_MODIFY_HTMLPAGE = "/admin/plugins/htmlpage/modify_htmlpage.html";

    // Jsp Definition
    private static final String JSP_DO_REMOVE_HTMLPAGE = "jsp/admin/plugins/htmlpage/DoRemoveHtmlPage.jsp";
    private static final String JSP_MANAGE_HTMLPAGE = "jsp/admin/plugins/htmlpage/ManageHtmlPage.jsp";
    private static final String JSP_CREATE_HTMLPAGE = "jsp/admin/plugins/htmlpage/CreateHtmlPage.jsp";
    private static final String JSP_MODIFY_HTMLPAGE = "jsp/admin/plugins/htmlpage/ModifyHtmlPage.jsp";
    private static final String JSP_REDIRECT_TO_MANAGE_HTMLPAGE = "ManageHtmlPage.jsp";
    
    private List<Integer> _listIdHtmlPages;
    
    @Inject 
    private IHtmlPageService _htmlPageService;

    /**
     * returns the template of the HtmlPageLists management
     * 
     * @param request
     *            The HttpRequest
     * @return template of lists management
     */
    public String getManageHtmlPage( HttpServletRequest request )
    {
        setPageTitleProperty( PROPERTY_PAGE_TITLE_HTMLPAGE_LIST );
        
        if ( request.getParameter( AbstractPaginator.PARAMETER_PAGE_INDEX) == null || _listIdHtmlPages == null || _listIdHtmlPages.isEmpty( ) )
        {
        	_listIdHtmlPages = getAuthorizedIdHtmlPagesList( );
        }
        
        Map<String, Object> model = getPaginatedListModel( request, MARK_LIST_HTMLPAGE_LIST, _listIdHtmlPages, JSP_MANAGE_HTMLPAGE );
        model.put( MARK_WORKGROUP_LABELS, getWorkgroupLabels( ) );
        model.put( SecurityTokenService.MARK_TOKEN, getSecurityTokenService( ).getToken( request, TEMPLATE_MANAGE_HTMLPAGE ) );

        HtmlTemplate templateList = AppTemplateService.getTemplate( TEMPLATE_MANAGE_HTMLPAGE, getLocale( ), model );

        return getAdminPage( templateList.getHtml( ) );
    }

    /**
     * Returns the ids of the html pages that the current user can manage: pages of his workgroups and pages of no workgroup
     *
     * @return the ids, in the order of the list of all the pages
     */
    private List<Integer> getAuthorizedIdHtmlPagesList( )
    {
        Set<Integer> setAuthorizedIds = AdminWorkgroupService.getAuthorizedCollection( HtmlPageHome.findAll( getPlugin( ) ), (User) getUser( ) ).stream( )
                .map( HtmlPage::getId ).collect( Collectors.toSet( ) );

        return HtmlPageHome.getIdHtmlPagesList( getPlugin( ) ).stream( ).filter( setAuthorizedIds::contains ).collect( Collectors.toList( ) );
    }

    /**
     * Tells whether the current user can manage an html page: its workgroup must be one of his workgroups, or no workgroup
     *
     * @param htmlPage
     *            the html page
     * @return true if the user belongs to the workgroup of the page
     */
    private boolean isAuthorized( HtmlPage htmlPage )
    {
        return AdminWorkgroupService.isAuthorized( htmlPage, (User) getUser( ) );
    }

    /**
     * Returns the labels of the workgroups of the current user, by workgroup key
     *
     * @return the label of each workgroup key the user can see, the key "all" included
     */
    private Map<String, String> getWorkgroupLabels( )
    {
        Map<String, String> mapLabels = new HashMap<>( );

        for ( ReferenceItem workgroup : AdminWorkgroupService.getUserWorkgroups( getUser( ), getLocale( ) ) )
        {
            mapLabels.put( workgroup.getCode( ), workgroup.getName( ) );
        }

        return mapLabels;
    }

    /**
     * Returns the form to create a htmlpage
     *
     * @param request
     *            The Http request
     * @return the html code of the htmlpage form
     */
    public String getCreateHtmlPage( HttpServletRequest request )
    {
        setPageTitleProperty( PROPERTY_PAGE_TITLE_CREATE );

        Map<String, Object> model = new HashMap<String, Object>( );
        ReferenceList workgroupsList = AdminWorkgroupService.getUserWorkgroups( getUser( ), getLocale( ) );
        model.put( MARK_WORKGROUPS_LIST, workgroupsList );
        model.put( MARK_WEBAPP_URL, AppPathService.getBaseUrl( request ) );
        model.put( MARK_PROD_URL, AppPathService.getProdUrl(request) );
        model.put( MARK_LOCALE, getLocale( ) );
        model.put( MARK_HTML_CONTENT, "" );
        model.put( MARK_ROLES_LIST, RoleHome.getRolesList( ) );
        model.put( MARK_STATUS, EnumStatus.getReferenceList( ) );
        model.put( SecurityTokenService.MARK_TOKEN, getSecurityTokenService( ).getToken( request, TEMPLATE_CREATE_HTMLPAGE ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_HTMLPAGE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Process the data capture form of a new htmlpage
     *
     * @param request
     *            The Http Request
     * @return The Jsp URL of the process result
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doCreateHtmlPage( HttpServletRequest request ) throws AccessDeniedException
    {	
    	HtmlPage htmlPage = new HtmlPage( );
    	fillHtmlPageValues( request, htmlPage );
    	if ( !isAuthorized( htmlPage ) )
    	{
    	    return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
    	}
    	String strReturnUrl = AppPathService.getBaseUrl( request ) + JSP_CREATE_HTMLPAGE;
        
        // Mandatory fields
        if( existsMandatoryFieldEmpty( request, htmlPage ) )
        {
            return AdminMessageService.getMessageUrlReturningTo( request, Messages.MANDATORY_FIELDS, AdminMessage.TYPE_STOP, strReturnUrl );
        }
               
        //Dates check         
        String error = checkHtmlPageDates( request, htmlPage, strReturnUrl );
        if( error != null )
        {
           return error;
        }       	
        
        if ( !getSecurityTokenService( ).validate( request, TEMPLATE_CREATE_HTMLPAGE ) )
        {
            throw new AccessDeniedException( ERROR_INVALID_TOKEN );
        }

		_htmlPageService.create( htmlPage, getPlugin( ) );

        // if the operation occurred well, redirects towards the list of the HtmlPages
        return JSP_REDIRECT_TO_MANAGE_HTMLPAGE;
    }

    /**
     * fills Html page object with data coming from the Http request
     * 
     * @param request
     *         The http request
     * @param htmlpage
     *         Thee html page object
     */
    private void fillHtmlPageValues( HttpServletRequest request, HtmlPage htmlpage )
    {
    	htmlpage.setDescription( request.getParameter( PARAMETER_HTMLPAGE_DESCRIPTION ) );
        htmlpage.setHtmlContent( request.getParameter( PARAMETER_HTMLPAGE_HTML_CONTENT ) );
        htmlpage.setStatus( Integer.parseInt( request.getParameter( PARAMETER_HTMLPAGE_STATUS ) ) );
        htmlpage.setWorkgroup( request.getParameter( PARAMETER_HTMLPAGE_WORKGROUP ) );
        htmlpage.setRole( request.getParameter( PARAMETER_HTMLPAGE_ROLE ) );
		htmlpage.setDateStart( HtmlPageUtil.convertToTimestamp( request.getParameter( PARAMETER_HTMLPAGE_DATE_START ) ) );
		htmlpage.setDateEnd( HtmlPageUtil.convertToTimestamp( request.getParameter( PARAMETER_HTMLPAGE_DATE_END ) ) );
    }
    
    /**
     * Checks that mandatory fields are filled
     * 
     * @param request
     * @param htmlpage
     * @return
     */
    private boolean existsMandatoryFieldEmpty( HttpServletRequest request, HtmlPage htmlpage )
    {
    	return  StringUtils.isBlank( htmlpage.getDescription( ) )  || StringUtils.isBlank( htmlpage.getHtmlContent( ) ) || 
    	        ( htmlpage.getStatus( ) == EnumStatus.conditioned.getId( )  && ( StringUtils.isBlank( request.getParameter( PARAMETER_HTMLPAGE_DATE_START ) ) || 
    	        		                                                         StringUtils.isBlank( request.getParameter( PARAMETER_HTMLPAGE_DATE_END ) ) ) );
    }
    
    /**
     * Checks that start date and end date are valid and that start date is before end date for html page with conditioned state
     * 
     * @param request
     *            The Http Request
     * @param htmlpage
     *            The Html page
     * @param strReturnUrl
     *            the URL of the screen of the form, opened by the button of an error message when there is no page to go back to
     * @return an error message if controls have failed, null otherwise
     */
    private String checkHtmlPageDates( HttpServletRequest request, HtmlPage htmlPage, String strReturnUrl )
    {
    	if( htmlPage.getStatus( ) == EnumStatus.conditioned.getId( ) )
        {
    		if ( htmlPage.getDateStart( ) == null )
            {
                return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_INVALID_DATE_START, AdminMessage.TYPE_STOP, strReturnUrl );
            }
            
            if ( htmlPage.getDateEnd( ) == null  )
            {
                return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_INVALID_DATE_END, AdminMessage.TYPE_STOP, strReturnUrl );
            }
            
            if( htmlPage.getDateEnd( ).before( htmlPage.getDateStart( ) ) )
            {
            	return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_INVALID_DATE_END_BEFORE_DATE_START, AdminMessage.TYPE_STOP, strReturnUrl );
            }
        }
    	
        return null;
    }
    
    /**
     * Process the data capture form of a new htmlpage from copy of other
     *
     * @param request
     *            The Http Request
     * @return The Jsp URL of the process result
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doDuplicateHtmlPage( HttpServletRequest request ) throws AccessDeniedException
    {
        if ( !getSecurityTokenService( ).validate( request, TEMPLATE_MANAGE_HTMLPAGE ) )
        {
            throw new AccessDeniedException( ERROR_INVALID_TOKEN );
        }

        int nId = Integer.parseInt( request.getParameter( PARAMETER_HTMLPAGE_ID ) );

        HtmlPage htmlpage = HtmlPageHome.findByPrimaryKey( nId, getPlugin( ) );
        // the page may have been removed meanwhile (other tab)
        if ( htmlpage == null )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_HTMLPAGE_INVALID, AdminMessage.TYPE_STOP );
        }
        if ( !isAuthorized( htmlpage ) )
        {
            return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
        }

        HtmlPage duplicateHtmlPage = new HtmlPage( );
        duplicateHtmlPage.setDescription( htmlpage.getDescription( ) );
        duplicateHtmlPage.setHtmlContent( htmlpage.getHtmlContent( ) );
        duplicateHtmlPage.setStatus( htmlpage.getStatus( ) );
        duplicateHtmlPage.setWorkgroup( htmlpage.getWorkgroup( ) );
        duplicateHtmlPage.setRole( htmlpage.getRole( ) );        
        duplicateHtmlPage.setDateStart( htmlpage.getDateStart() ); 
        duplicateHtmlPage.setDateEnd( htmlpage.getDateEnd() );

        _htmlPageService.create( duplicateHtmlPage, getPlugin( ) );

        // if the operation occurred well, redirects towards the list of the HtmlPages
        return JSP_REDIRECT_TO_MANAGE_HTMLPAGE;
    }

    /**
     * Returns the form to update info about a htmlPage
     *
     * @param request
     *            The Http request
     * @return The HTML form to update info
     */
    public String getModifyHtmlPage( HttpServletRequest request )
    {
        setPageTitleProperty( PROPERTY_PAGE_TITLE_MODIFY );

        String strHtmlPageId = request.getParameter( PARAMETER_HTMLPAGE_ID );
        
        if ( !StringUtils.isNumeric( strHtmlPageId ) )
        {
            LOGGER.debug( "The html page to modify does not exist or its id is not a number" );

            return getManageHtmlPage( request );
        }
        
        HtmlPage htmlPage = HtmlPageHome.findByPrimaryKey( Integer.parseInt( strHtmlPageId ), getPlugin( ) );
        if ( htmlPage == null )
        {
            LOGGER.debug( "The html page to modify does not exist or its id is not a number" );

            return getManageHtmlPage( request );
        }
        if ( !isAuthorized( htmlPage ) )
        {
            // it belongs to another workgroup
            SecurityRefusalLog.log( SecurityRefusalLog.EVENT_ACCESS_DENIED, SecurityRefusalLog.REASON_NOT_ALLOWED, getUser( ).getAccessCode( ), request, "htmlpage:" + htmlPage.getId( ) );

            return getManageHtmlPage( request );
        }

        Map<String, Object> model = new HashMap<String, Object>( );
        ReferenceList workgroupsList = AdminWorkgroupService.getUserWorkgroups( getUser( ), getLocale( ) );
        model.put( MARK_WORKGROUPS_LIST, workgroupsList );
        model.put( MARK_WEBAPP_URL, AppPathService.getBaseUrl( request ) );
        model.put( MARK_PROD_URL, AppPathService.getProdUrl(request) );
        model.put( MARK_LOCALE, getLocale( ) );
        model.put( MARK_HTMLPAGE, htmlPage );
        model.put( MARK_ROLES_LIST, RoleHome.getRolesList( ) );
        model.put( MARK_STATUS, EnumStatus.getReferenceList( ) );
        model.put( SecurityTokenService.MARK_TOKEN, getSecurityTokenService( ).getToken( request, TEMPLATE_MODIFY_HTMLPAGE ) );
        
        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_HTMLPAGE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Process the change form of a htmlPage
     *
     * @param request
     *            The Http request
     * @return The Jsp URL of the process result
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doModifyHtmlPage( HttpServletRequest request ) throws AccessDeniedException
    {
    	int nId = Integer.parseInt( request.getParameter( PARAMETER_HTMLPAGE_ID ) );
    	
    	HtmlPage htmlPage = HtmlPageHome.findByPrimaryKey( nId, getPlugin( ) );
    	// the page may have been removed meanwhile (other tab)
    	if ( htmlPage == null )
    	{
    	    return AdminMessageService.getMessageUrl( request, MESSAGE_HTMLPAGE_INVALID, AdminMessage.TYPE_STOP );
    	}
    	// the page and the workgroup given to it must belong to the workgroups of the administrator
    	if ( !isAuthorized( htmlPage ) )
    	{
    	    return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
    	}
    	fillHtmlPageValues( request, htmlPage );
    	if ( !isAuthorized( htmlPage ) )
    	{
    	    return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
    	}
    	String strReturnUrl = getJspModifyHtmlPage( request, nId );

    	// Mandatory fields
        if( existsMandatoryFieldEmpty( request, htmlPage ) )
        {
            return AdminMessageService.getMessageUrlReturningTo( request, Messages.MANDATORY_FIELDS, AdminMessage.TYPE_STOP, strReturnUrl );
        }
               
        //Dates check
        String error = checkHtmlPageDates( request, htmlPage, strReturnUrl );
        if( error != null )
        {
            return error;
        }

        if ( !getSecurityTokenService( ).validate( request, TEMPLATE_MODIFY_HTMLPAGE ) )
        {
            throw new AccessDeniedException( ERROR_INVALID_TOKEN );
        }

        _htmlPageService.update( htmlPage, getPlugin( ) );

        // if the operation occurred well, redirects towards the list of the HtmlPages
        return JSP_REDIRECT_TO_MANAGE_HTMLPAGE;
    }

    /**
     * Manages the removal form of a htmlPage whose identifier is in the http request
     *
     * @param request
     *            The Http request
     * @return the html code to confirm, or an error message when the identifier names no html page
     */
    public String getConfirmRemoveHtmlPage( HttpServletRequest request )
    {
        String strIdHtmlPage = request.getParameter( PARAMETER_HTMLPAGE_ID );

        if ( !StringUtils.isNumeric( strIdHtmlPage ) || HtmlPageHome.findByPrimaryKey( Integer.parseInt( strIdHtmlPage ), getPlugin( ) ) == null )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_HTMLPAGE_INVALID, AdminMessage.TYPE_STOP );
        }
        if ( !isAuthorized( HtmlPageHome.findByPrimaryKey( Integer.parseInt( strIdHtmlPage ), getPlugin( ) ) ) )
        {
            return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
        }

        int nIdHtmlPage = Integer.parseInt( strIdHtmlPage );

        UrlItem url = new UrlItem( JSP_DO_REMOVE_HTMLPAGE );
        url.addParameter( PARAMETER_HTMLPAGE_ID, nIdHtmlPage );
        url.addParameter( PARAMETER_ID_HTMLPAGE_LIST, request.getParameter( PARAMETER_ID_HTMLPAGE_LIST ) );

        Map<String, Object> parameters = new HashMap<>( );
        parameters.put( SecurityTokenService.PARAMETER_TOKEN, getSecurityTokenService( ).getToken( request, JSP_DO_REMOVE_HTMLPAGE ) );

        Object [ ] args = {
                request.getParameter( PARAMETER_HTMLPAGE_DESCRIPTION )
        };

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_HTMLPAGE, args, null, url.getUrl( ), null, AdminMessage.TYPE_CONFIRMATION,
                parameters );
    }

    /**
     * Treats the removal form of a htmlPage
     *
     * @param request
     *            The Http request
     * @return the jsp URL to display the form to manage htmlPages
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doRemoveHtmlPage( HttpServletRequest request ) throws AccessDeniedException
    {
        if ( !getSecurityTokenService( ).validate( request, JSP_DO_REMOVE_HTMLPAGE ) )
        {
            throw new AccessDeniedException( ERROR_INVALID_TOKEN );
        }

    	int nIdHtmlPage = Integer.parseInt( request.getParameter( PARAMETER_HTMLPAGE_ID ) );

        HtmlPage htmlPage = HtmlPageHome.findByPrimaryKey( nIdHtmlPage, getPlugin( ) );
        // the page may have been removed meanwhile (other tab)
        if ( htmlPage == null )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_HTMLPAGE_INVALID, AdminMessage.TYPE_STOP );
        }
        if ( !isAuthorized( htmlPage ) )
        {
            return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, AdminMessage.TYPE_STOP );
        }
        _htmlPageService.remove( htmlPage, getPlugin( ) );

        // if the operation occurred well, redirects towards the list of the HtmlPages
        return JSP_REDIRECT_TO_MANAGE_HTMLPAGE;
    }

    /**
     * Return the url of the jsp modify html page
     * 
     * @param request
     *            The Http request
     * @param nIdHtmlPage
     *            the id of the html page
     * @return the url of the jsp modify html page
     */
    private String getJspModifyHtmlPage( HttpServletRequest request, int nIdHtmlPage )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_MODIFY_HTMLPAGE );
        url.addParameter( PARAMETER_HTMLPAGE_ID, nIdHtmlPage );

        return url.getUrl( );
    }
    
    /**
     * {@inheritDoc }
     */
	@Override
	List<HtmlPage> getItemsFromIds( List<Integer> listIds ) 
	{
		List<HtmlPage> listHtmlPage = HtmlPageHome.getHtmlPagesListByIds( listIds, getPlugin( ) );
		
		// keep original order
        return listHtmlPage.stream( )
                           .sorted( Comparator.comparingInt( htmlPage -> listIds.indexOf( htmlPage.getId( ) ) ) )
                           .collect( Collectors.toList( ) );
	}
     
}
