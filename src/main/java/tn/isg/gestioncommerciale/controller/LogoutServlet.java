/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.controller;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(name = "LogoutServlet", urlPatterns = {"/logout"})
public class LogoutServlet extends HttpServlet {

    // Reject logout requests using GET
    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Allow", "POST");

        response.sendError(
                HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }


    // Process secure logout
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        // Retrieve the existing session
        HttpSession session =
                request.getSession(false);

        // Invalidate the session
        if (session != null) {

            session.invalidate();
        }

        // Prevent response caching
        response.setHeader(
                "Cache-Control", "no-store");

        // Redirect to the login page
        WebUtils.redirect(
                request, response, "/login");
    }
}

